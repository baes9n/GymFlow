package com.gymflow.api.service;

import com.gymflow.api.dto.RestablecerPasswordRequest;
import com.gymflow.api.dto.SolicitarRecuperacionPasswordRequest;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.RecuperacionPassword;
import com.gymflow.api.model.Usuario;
import com.gymflow.api.repository.RecuperacionPasswordRepository;
import com.gymflow.api.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecuperacionPasswordService {
    private final UsuarioRepository usuarios;
    private final RecuperacionPasswordRepository recuperaciones;
    private final PasswordEncoder encoder;
    private final CorreoApiService correo;
    private final SecureRandom random = new SecureRandom();

    public RecuperacionPasswordService(UsuarioRepository usuarios,
            RecuperacionPasswordRepository recuperaciones,
            PasswordEncoder encoder, CorreoApiService correo) {
        this.usuarios = usuarios;
        this.recuperaciones = recuperaciones;
        this.encoder = encoder;
        this.correo = correo;
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Respuesta pública neutra: nunca comunica si el usuario existe o está activo.
     * Bloquea primero el usuario para serializar peticiones simultáneas.
     * El controlador oculta errores de envío; al propagarse una excepción,
     * Spring revierte la transacción y no deja un token huérfano.
     */
    @Transactional
    public void solicitar(SolicitarRecuperacionPasswordRequest solicitud) {
        String address = solicitud.correo().strip().toLowerCase(Locale.ROOT);
        Optional<Usuario> encontrado = usuarios.findByCorreoIgnoreCase(address);
        if (encontrado.isEmpty() || !encontrado.get().isActivo()) return;

        Usuario usuario = usuarios.bloquearPorId(encontrado.get().getId()).orElse(null);
        if (usuario == null || !usuario.isActivo()) return;

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        RecuperacionPassword recuperacion = recuperaciones.findById(usuario.getId()).orElse(null);
        if (recuperacion != null && recuperacion.getCreadoEn().isAfter(now.minusMinutes(2))) return;
        if (recuperacion == null) recuperacion = new RecuperacionPassword();

        if (recuperacion.getVentanaInicio() == null || recuperacion.getVentanaInicio().isBefore(now.minusHours(24))) {
            recuperacion.setVentanaInicio(now);
            recuperacion.setEnviosVentana(0);
        }
        if (recuperacion.getEnviosVentana() >= 5) return;

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        recuperacion.setUsuarioId(usuario.getId());
        recuperacion.setTokenHash(hash(raw));
        recuperacion.setCreadoEn(now);
        recuperacion.setExpiraEn(now.plusMinutes(30));
        recuperacion.setEnviosVentana(recuperacion.getEnviosVentana() + 1);
        recuperaciones.saveAndFlush(recuperacion);
        correo.enviarRecuperacion(usuario.getCorreo(), usuario.getNombre(),
                correo.urlPublica("/restablecer-contrasena", raw));
    }

    @Transactional
    public void restablecer(RestablecerPasswordRequest solicitud) {
        String raw = solicitud.token();
        if (raw == null || !raw.matches("[A-Za-z0-9_-]{43}")) {
            throw enlaceInvalido();
        }
        String tokenHash = hash(raw);
        RecuperacionPassword lectura = recuperaciones.findByTokenHash(tokenHash)
                .orElseThrow(RecuperacionPasswordService::enlaceInvalido);

        // Mismo orden de bloqueo que solicitar(): usuario -> token.
        Usuario usuario = usuarios.bloquearPorId(lectura.getUsuarioId())
                .orElseThrow(RecuperacionPasswordService::enlaceInvalido);
        RecuperacionPassword recuperacion = recuperaciones.bloquearPorUsuarioId(usuario.getId())
                .orElseThrow(RecuperacionPasswordService::enlaceInvalido);

        if (!MessageDigest.isEqual(recuperacion.getTokenHash().getBytes(StandardCharsets.US_ASCII),
                tokenHash.getBytes(StandardCharsets.US_ASCII))
                || !recuperacion.getExpiraEn().isAfter(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw enlaceInvalido();
        }
        if (!usuario.isActivo()) throw enlaceInvalido();
        if (encoder.matches(solicitud.nuevaPassword(), usuario.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La nueva contraseña debe ser diferente a la anterior");
        }

        usuario.setPasswordHash(encoder.encode(solicitud.nuevaPassword()));
        usuario.invalidarSesiones(); // invalida también los JWT ya emitidos.
        usuarios.saveAndFlush(usuario);
        recuperaciones.delete(recuperacion); // uso único.
        recuperaciones.flush();
        // No modifica correoVerificado: restablecer clave no activa la cuenta.
    }

    private static ApiException enlaceInvalido() {
        return new ApiException(HttpStatus.BAD_REQUEST,
                "El enlace no es válido, ya se utilizó o ha caducado. Solicita otro.");
    }
}
