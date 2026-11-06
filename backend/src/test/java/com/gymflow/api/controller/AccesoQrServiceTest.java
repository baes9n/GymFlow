package com.gymflow.api.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.model.enums.*;
import com.gymflow.api.repository.*;
import com.gymflow.api.service.*;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

class AccesoQrServiceTest {
    private final UsuarioRepository usuarios=mock(UsuarioRepository.class);
    private final MembresiaRepository membresias=mock(MembresiaRepository.class);
    private final TerminalAccesoRepository terminales=mock(TerminalAccesoRepository.class);
    private final CredencialAccesoRepository credenciales=mock(CredencialAccesoRepository.class);
    private final AsistenciaService asistencias=mock(AsistenciaService.class);
    private final AccesoQrService servicio=new AccesoQrService(usuarios,membresias,terminales,credenciales,asistencias);

    @Test
    void qrSePuedeLeerYCambiaEnCadaEmision() throws Exception {
        Usuario cliente=new Usuario();cliente.setRol(RolUsuario.CLIENTE);cliente.setEstado(EstadoUsuario.ACTIVO);
        Membresia membresia=new Membresia();membresia.setEstado(EstadoMembresia.ACTIVA);
        membresia.setInicioEn(OffsetDateTime.now(ZoneOffset.UTC).minusDays(1));
        membresia.setVenceEn(OffsetDateTime.now(ZoneOffset.UTC).plusDays(5));
        when(usuarios.bloquearPorId(42L)).thenReturn(Optional.of(cliente));
        when(membresias.findByCliente_Id(42L)).thenReturn(Optional.of(membresia));
        CredencialQrResponse uno=servicio.crearCredencial(42L);
        CredencialQrResponse dos=servicio.crearCredencial(42L);
        String qr1=leerQr(uno.imagenBase64());String qr2=leerQr(dos.imagenBase64());
        assertTrue(qr1.startsWith("GF1-"));assertNotEquals(qr1,qr2);
        assertEquals(35,uno.duracionSegundos());
        ArgumentCaptor<CredencialAcceso> captor=ArgumentCaptor.forClass(CredencialAcceso.class);
        verify(credenciales,times(2)).save(captor.capture());
        assertFalse(captor.getAllValues().get(0).getTokenHash().contains(qr1));
        verify(credenciales,times(2)).revocarAnteriores(eq(42L),any());
    }

    @Test
    void sinMembresiaNoEmiteQr(){
        Usuario cliente=new Usuario();cliente.setRol(RolUsuario.CLIENTE);cliente.setEstado(EstadoUsuario.ACTIVO);
        when(usuarios.bloquearPorId(17L)).thenReturn(Optional.of(cliente));
        ApiException err=assertThrows(ApiException.class,()->servicio.crearCredencial(17L));
        assertEquals(HttpStatus.CONFLICT,err.getStatus());
        verifyNoInteractions(credenciales);
    }

    @Test
    void terminalDesconocidaNoRegistraIngreso(){
        ApiException err=assertThrows(ApiException.class,()->servicio.registrar("GFT-XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX",new LecturaQrRequest("GF1-XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX")));
        assertEquals(HttpStatus.UNAUTHORIZED,err.getStatus());
        verifyNoInteractions(asistencias);
    }

    private String leerQr(String base64) throws Exception{
        byte[] png=Base64.getDecoder().decode(base64);
        BufferedImage img=ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(img);
        int width=img.getWidth(),height=img.getHeight();
        int[] pixels=img.getRGB(0,0,width,height,null,0,width);
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(width,height,pixels)))).getText();
    }
}
