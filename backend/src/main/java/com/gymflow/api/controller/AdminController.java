package com.gymflow.api.controller;

import com.gymflow.api.dto.*;
import com.gymflow.api.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final UsuarioService usuarios;
    public AdminController(UsuarioService usuarios) { this.usuarios=usuarios; }

    @GetMapping("/panel")
    public Map<String, String> panel() {
        return Map.of("mensaje", "Panel administrativo GymFlow disponible");
    }

    @GetMapping("/usuarios")
    public List<UsuarioResponse> listar() { return usuarios.listar(); }

    @PostMapping(value="/usuarios", consumes=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody CrearUsuarioRequest entrada) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarios.crearDesdeAdmin(entrada));
    }

    @PutMapping("/usuarios/{id}/datos")
    public UsuarioResponse datos(@PathVariable Long id,@Valid @RequestBody DatosFacturacionRequest req) {
        return usuarios.actualizarDatos(id,req);
    }

    @PatchMapping("/usuarios/{id}/estado")
    public UsuarioResponse estado(@PathVariable Long id,
            @Valid @RequestBody CambiarEstadoRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        return usuarios.cambiarEstado(id, req.estado(), Long.parseLong(jwt.getSubject()));
    }
}
