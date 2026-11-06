package com.gymflow.api.controller;

import com.gymflow.api.dto.*;
import com.gymflow.api.service.AuthService;
import com.gymflow.api.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final com.gymflow.api.service.RecuperacionPasswordService recuperacion;
    private final UsuarioService usuarios;
    private final com.gymflow.api.service.VerificacionCorreoService verificacion;
    public AuthController(AuthService auth, UsuarioService usuarios,
                          com.gymflow.api.service.VerificacionCorreoService verificacion,
                          com.gymflow.api.service.RecuperacionPasswordService recuperacion) {
        this.auth=auth; this.usuarios=usuarios;this.verificacion=verificacion;this.recuperacion=recuperacion;
    }

    @PostMapping(value="/login", consumes=MediaType.APPLICATION_JSON_VALUE)
    public LoginResponse login(@Valid @RequestBody LoginRequest entrada) { return auth.login(entrada); }

    @PostMapping(value="/registro", consumes=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RegistroPendienteResponse> registro(@Valid @RequestBody RegistroClienteRequest entrada) {
        UsuarioResponse u=usuarios.registrarCliente(entrada);
        boolean enviado=true;
        try {verificacion.enviarRegistro(u.id());}
        catch(com.gymflow.api.exception.ApiException e){
            // La cuenta ya fue creada: mantenerla pendiente y permitir reenvío.
            enviado=false;
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(new RegistroPendienteResponse(
                enviado?"Revisa tu correo para activar la cuenta":"Cuenta creada. Solicita el reenvío del correo de activación.",
                u.correo(),enviado));
    }

    @PostMapping("/verificacion/reenviar")
    public java.util.Map<String,String> reenviar(@Valid @RequestBody ReenviarVerificacionRequest request) {
        verificacion.reenviar(request);
        return java.util.Map.of("mensaje","Si hay una cuenta pendiente, recibirá un enlace de verificación.");
    }

    @PostMapping("/verificacion/confirmar")
    public java.util.Map<String,String> confirmarCuenta(@Valid @RequestBody VerificarCuentaRequest request) {
        verificacion.confirmar(request.token());
        return java.util.Map.of("mensaje","Correo verificado. Ya puedes iniciar sesión.");
    }

    /** Respuesta idéntica para direcciones existentes e inexistentes. */
    @PostMapping("/password/solicitar")
    public java.util.Map<String,String> solicitarPassword(
            @Valid @RequestBody SolicitarRecuperacionPasswordRequest request) {
        try {
            recuperacion.solicitar(request);
        } catch (com.gymflow.api.exception.ApiException ex) {
            // Fallos del correo no deben revelar la existencia de una cuenta.
            // Al propagarse desde el servicio transaccional, el token se revierte.
        }
        return java.util.Map.of("mensaje",
                "Si existe una cuenta activa con ese correo, recibirás un enlace para restablecer la contraseña.");
    }

    @PostMapping("/password/restablecer")
    public java.util.Map<String,String> restablecerPassword(
            @Valid @RequestBody RestablecerPasswordRequest request) {
        recuperacion.restablecer(request);
        return java.util.Map.of("mensaje",
                "Tu contraseña se actualizó correctamente. Inicia sesión con la nueva contraseña.");
    }

    @GetMapping("/me")
    public UsuarioResponse me(@AuthenticationPrincipal Jwt jwt) {
        return auth.me(Long.parseLong(jwt.getSubject()));
    }
}
