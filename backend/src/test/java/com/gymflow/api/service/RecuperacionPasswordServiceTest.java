package com.gymflow.api.service;

import com.gymflow.api.dto.RestablecerPasswordRequest;
import com.gymflow.api.dto.SolicitarRecuperacionPasswordRequest;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.RecuperacionPassword;
import com.gymflow.api.model.Usuario;
import com.gymflow.api.model.enums.EstadoUsuario;
import com.gymflow.api.repository.RecuperacionPasswordRepository;
import com.gymflow.api.repository.UsuarioRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RecuperacionPasswordServiceTest {
    private UsuarioRepository usuarios;
    private RecuperacionPasswordRepository tokens;
    private PasswordEncoder encoder;
    private CorreoApiService correo;
    private RecuperacionPasswordService servicio;

    @BeforeEach
    void setup() {
        usuarios = mock(UsuarioRepository.class);
        tokens = mock(RecuperacionPasswordRepository.class);
        encoder = mock(PasswordEncoder.class);
        correo = mock(CorreoApiService.class);
        servicio = new RecuperacionPasswordService(usuarios, tokens, encoder, correo);
    }

    private static Usuario usuario() {
        Usuario u = new Usuario();
        u.setCorreo("cliente@example.org");
        u.setNombre("Prueba");
        u.setPasswordHash("hash-viejo");
        u.setEstado(EstadoUsuario.ACTIVO);
        return u;
    }

    @Test
    void cuentaInexistenteNoEnviaNiGuardaToken() {
        when(usuarios.findByCorreoIgnoreCase("inexistente@example.org")).thenReturn(Optional.empty());
        assertDoesNotThrow(() -> servicio.solicitar(
                new SolicitarRecuperacionPasswordRequest("inexistente@example.org")));
        verifyNoInteractions(correo, tokens);
    }

    @Test
    void cuentaInactivaNoEnvia() {
        Usuario u = usuario();
        u.setEstado(EstadoUsuario.INACTIVO);
        when(usuarios.findByCorreoIgnoreCase(u.getCorreo())).thenReturn(Optional.of(u));
        servicio.solicitar(new SolicitarRecuperacionPasswordRequest(u.getCorreo()));
        verifyNoInteractions(correo, tokens);
    }

    @Test
    void nuevoEnlaceSeEnvíaYAlmacenaSoloSuHash() {
        Usuario u = usuario();
        // El servicio solo necesita un identificador para bloquear por ID.
        org.springframework.test.util.ReflectionTestUtils.setField(u, "id", 42L);
        when(usuarios.findByCorreoIgnoreCase(u.getCorreo())).thenReturn(Optional.of(u));
        when(usuarios.bloquearPorId(42L)).thenReturn(Optional.of(u));
        when(tokens.findById(42L)).thenReturn(Optional.empty());
        when(correo.urlPublica(eq("/restablecer-contrasena"), anyString()))
                .thenAnswer(inv -> "https://gymflow.example/restablecer-contrasena?token=" + inv.getArgument(1, String.class));

        OffsetDateTime antes = OffsetDateTime.now(ZoneOffset.UTC);
        servicio.solicitar(new SolicitarRecuperacionPasswordRequest(" Cliente@Example.Org "));
        // Los emails se normalizan a minúsculas para buscar la cuenta.
        ArgumentCaptor<RecuperacionPassword> guardado = ArgumentCaptor.forClass(RecuperacionPassword.class);
        verify(tokens).saveAndFlush(guardado.capture());
        RecuperacionPassword t = guardado.getValue();
        assertEquals(42L, t.getUsuarioId());
        assertTrue(t.getCreadoEn().isAfter(antes.minusSeconds(1)));
        assertTrue(t.getExpiraEn().isAfter(antes.plusMinutes(29)));
        assertTrue(Pattern.matches("[0-9a-f]{64}", t.getTokenHash()));
        assertEquals(1, t.getEnviosVentana());
        ArgumentCaptor<String> enlace = ArgumentCaptor.forClass(String.class);
        verify(correo).enviarRecuperacion(eq("cliente@example.org"), eq("Prueba"), enlace.capture());
        String raw = enlace.getValue().split("token=", 2)[1];
        assertTrue(Pattern.matches("[A-Za-z0-9_-]{43}", raw));
        assertNotEquals(raw, t.getTokenHash());
    }

    @Test
    void limitaReintentosConMenosDeDosMinutos() {
        Usuario u = usuario();
        org.springframework.test.util.ReflectionTestUtils.setField(u, "id", 42L);
        RecuperacionPassword t = new RecuperacionPassword();
        t.setCreadoEn(OffsetDateTime.now(ZoneOffset.UTC).minusSeconds(20));
        when(usuarios.findByCorreoIgnoreCase(u.getCorreo())).thenReturn(Optional.of(u));
        when(usuarios.bloquearPorId(42L)).thenReturn(Optional.of(u));
        when(tokens.findById(42L)).thenReturn(Optional.of(t));
        servicio.solicitar(new SolicitarRecuperacionPasswordRequest(u.getCorreo()));
        verify(tokens, never()).saveAndFlush(any());
        verifyNoInteractions(correo);
    }

    @Test
    void tokenMalFormadoSeRechazaSinConsultarBase() {
        ApiException e = assertThrows(ApiException.class, () ->
                servicio.restablecer(new RestablecerPasswordRequest("abc", "NuevaPasswordSegura123")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        verifyNoInteractions(usuarios, tokens, correo);
    }

    @Test
    void enlaceCaducadoNoCambiaPassword() {
        Usuario u = usuario();
        org.springframework.test.util.ReflectionTestUtils.setField(u, "id", 42L);
        RecuperacionPassword t = new RecuperacionPassword();
        t.setUsuarioId(42L);
        String raw = "A".repeat(43);
        String hashed = java.util.HexFormat.of().formatHex(sha256(raw));
        t.setTokenHash(hashed);
        t.setExpiraEn(OffsetDateTime.now(ZoneOffset.UTC).minusSeconds(1));
        when(tokens.findByTokenHash(hashed)).thenReturn(Optional.of(t));
        when(usuarios.bloquearPorId(42L)).thenReturn(Optional.of(u));
        when(tokens.bloquearPorUsuarioId(42L)).thenReturn(Optional.of(t));
        assertThrows(ApiException.class, () ->
                servicio.restablecer(new RestablecerPasswordRequest(raw, "NuevaPasswordSegura123")));
        verify(usuarios, never()).saveAndFlush(any());
        verify(tokens, never()).delete(any(RecuperacionPassword.class));
        verify(tokens, never()).flush();
    }

    @Test
    void nuevaPasswordInvalidaSesionesYConsumeToken() {
        Usuario u = usuario();
        org.springframework.test.util.ReflectionTestUtils.setField(u, "id", 42L);
        RecuperacionPassword t = new RecuperacionPassword();
        t.setUsuarioId(42L);
        String raw = "B".repeat(43);
        String hashed = java.util.HexFormat.of().formatHex(sha256(raw));
        t.setTokenHash(hashed);
        t.setExpiraEn(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10));
        when(tokens.findByTokenHash(hashed)).thenReturn(Optional.of(t));
        when(usuarios.bloquearPorId(42L)).thenReturn(Optional.of(u));
        when(tokens.bloquearPorUsuarioId(42L)).thenReturn(Optional.of(t));
        when(encoder.matches("NuevaPasswordSegura123", "hash-viejo")).thenReturn(false);
        when(encoder.encode("NuevaPasswordSegura123")).thenReturn("hash-nuevo");
        int versionAnterior = u.getCredencialVersion();

        servicio.restablecer(new RestablecerPasswordRequest(raw, "NuevaPasswordSegura123"));

        assertEquals("hash-nuevo", u.getPasswordHash());
        assertEquals(versionAnterior + 1, u.getCredencialVersion());
        verify(usuarios).saveAndFlush(u);
        verify(tokens).delete(t);
        verify(tokens).flush();
        verifyNoInteractions(correo);
    }

    @Test
    void rechazaReutilizarLaPasswordActualSinConsumirElEnlace() {
        Usuario u = usuario();
        org.springframework.test.util.ReflectionTestUtils.setField(u, "id", 42L);
        RecuperacionPassword t = new RecuperacionPassword();
        t.setUsuarioId(42L);
        String raw = "D".repeat(43);
        String hashed = java.util.HexFormat.of().formatHex(sha256(raw));
        t.setTokenHash(hashed);
        t.setExpiraEn(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10));
        when(tokens.findByTokenHash(hashed)).thenReturn(Optional.of(t));
        when(usuarios.bloquearPorId(42L)).thenReturn(Optional.of(u));
        when(tokens.bloquearPorUsuarioId(42L)).thenReturn(Optional.of(t));
        when(encoder.matches("IgualAlaAnterior123", "hash-viejo")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () ->
                servicio.restablecer(new RestablecerPasswordRequest(raw, "IgualAlaAnterior123")));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("hash-viejo", u.getPasswordHash());
        verify(tokens, never()).delete(any(RecuperacionPassword.class));
        verify(tokens, never()).flush();
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    void tokenYaConsumidoNoSePuedeReutilizar() {
        String raw = "C".repeat(43);
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.empty());
        assertThrows(ApiException.class, () ->
                servicio.restablecer(new RestablecerPasswordRequest(raw, "NuevaPasswordSegura123")));
        verify(usuarios, never()).saveAndFlush(any());
    }

    private static byte[] sha256(String raw) {
        try {
            return java.security.MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
