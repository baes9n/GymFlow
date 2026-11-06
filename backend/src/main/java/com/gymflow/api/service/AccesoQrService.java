package com.gymflow.api.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.model.enums.*;
import com.gymflow.api.repository.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccesoQrService {
    private static final int DURACION=35;
    private final SecureRandom aleatorio=new SecureRandom();
    private final UsuarioRepository usuarios;
    private final MembresiaRepository membresias;
    private final TerminalAccesoRepository terminales;
    private final CredencialAccesoRepository credenciales;
    private final AsistenciaService asistencias;
    public AccesoQrService(UsuarioRepository usuarios,MembresiaRepository membresias,
            TerminalAccesoRepository terminales,CredencialAccesoRepository credenciales,
            AsistenciaService asistencias){
        this.usuarios=usuarios;this.membresias=membresias;this.terminales=terminales;
        this.credenciales=credenciales;this.asistencias=asistencias;
    }
    private String nuevoSecreto(){byte[] b=new byte[32];aleatorio.nextBytes(b);return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
    private String sha256(String raw){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}}
    private OffsetDateTime ahora(){return OffsetDateTime.now(ZoneOffset.UTC);}

    @Transactional
    public CredencialQrResponse crearCredencial(Long clienteId){
        Usuario u=usuarios.bloquearPorId(clienteId).orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Cuenta no encontrada"));
        if(!u.isActivo()||u.getRol()!=RolUsuario.CLIENTE)throw new ApiException(HttpStatus.FORBIDDEN,"Cuenta sin acceso");
        var m=membresias.findByCliente_Id(clienteId).orElseThrow(()->new ApiException(HttpStatus.CONFLICT,"Necesitas una membresía vigente"));
        OffsetDateTime now=ahora();
        if(m.getEstado()!=EstadoMembresia.ACTIVA||m.getInicioEn().isAfter(now)||!m.getVenceEn().isAfter(now))
            throw new ApiException(HttpStatus.CONFLICT,"Tu membresía no está vigente");
        credenciales.revocarAnteriores(clienteId,now);
        String codigo="GF1-"+nuevoSecreto();
        CredencialAcceso c=new CredencialAcceso();c.setCliente(u);c.setTokenHash(sha256(codigo));
        c.setCreadaEn(now);c.setExpiraEn(now.plusSeconds(DURACION));credenciales.save(c);
        return new CredencialQrResponse(qrBase64(codigo),c.getExpiraEn(),DURACION);
    }

    private String qrBase64(String raw){
        try{
            var hints=Map.of(EncodeHintType.ERROR_CORRECTION,ErrorCorrectionLevel.M,EncodeHintType.MARGIN,2);
            BitMatrix bits=new QRCodeWriter().encode(raw,BarcodeFormat.QR_CODE,380,380,hints);
            BufferedImage img=new BufferedImage(bits.getWidth(),bits.getHeight(),BufferedImage.TYPE_INT_RGB);
            for(int y=0;y<bits.getHeight();y++)for(int x=0;x<bits.getWidth();x++)img.setRGB(x,y,bits.get(x,y)?0x102723:0xFFFFFF);
            ByteArrayOutputStream out=new ByteArrayOutputStream();ImageIO.write(img,"png",out);
            return Base64.getEncoder().encodeToString(out.toByteArray());
        }catch(WriterException|java.io.IOException e){throw new IllegalStateException("No se pudo producir el QR",e);}
    }

    @Transactional
    public TerminalCreadaResponse crearTerminal(CrearTerminalRequest req){
        String clave="GFT-"+nuevoSecreto();
        TerminalAcceso t=new TerminalAcceso();t.setNombre(req.nombre().trim());t.setSecretoHash(sha256(clave));
        terminales.saveAndFlush(t);
        return new TerminalCreadaResponse(TerminalAccesoResponse.de(t),clave);
    }
    @Transactional(readOnly=true)
    public List<TerminalAccesoResponse> listarTerminales(){return terminales.findAll().stream().map(TerminalAccesoResponse::de).toList();}
    @Transactional
    public TerminalAccesoResponse revocarTerminal(Long id){
        TerminalAcceso t=terminales.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Terminal no encontrada"));
        t.setActiva(false);t.setRevocadaEn(ahora());return TerminalAccesoResponse.de(t);
    }

    /** Solo una terminal emparejada puede usar este endpoint. La clave no se registra en el historial. */
    @Transactional
    public ResultadoAccesoQr registrar(String claveTerminal,LecturaQrRequest req){
        if(claveTerminal==null||!claveTerminal.matches("GFT-[A-Za-z0-9_-]{40,50}"))
            throw new ApiException(HttpStatus.UNAUTHORIZED,"Terminal no autorizada");
        TerminalAcceso t=terminales.findBySecretoHash(sha256(claveTerminal))
            .filter(TerminalAcceso::isActiva)
            .orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Terminal no autorizada o revocada"));
        if(!req.codigo().matches("GF1-[A-Za-z0-9_-]{40,50}"))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Código QR no reconocido");
        String hash=sha256(req.codigo());
        CredencialAcceso previa=credenciales.findByTokenHash(hash)
            .orElseThrow(()->new ApiException(HttpStatus.GONE,"QR caducado o no válido"));
        // Orden de bloqueos coherente: cliente, después credencial. Evita carreras con refresco de QR.
        Usuario u=usuarios.bloquearPorId(previa.getCliente().getId())
            .orElseThrow(()->new ApiException(HttpStatus.GONE,"Cliente no encontrado"));
        CredencialAcceso c=credenciales.bloquearPorId(previa.getId())
            .orElseThrow(()->new ApiException(HttpStatus.GONE,"QR no válido"));
        OffsetDateTime now=ahora();
        if(c.getRevocadaEn()!=null||c.getUtilizadaEn()!=null||!c.getExpiraEn().isAfter(now))
            throw new ApiException(HttpStatus.GONE,"QR utilizado o caducado. Genera uno nuevo");
        AsistenciaResponse a=asistencias.registrarConQr(u,t);
        c.setUtilizadaEn(now);
        t.setUltimoUsoEn(now);
        return new ResultadoAccesoQr("AUTORIZADO",u.getNombre()+" "+u.getApellido(),a.fechaHora(),a.id());
    }
}
