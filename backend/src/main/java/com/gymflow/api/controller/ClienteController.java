package com.gymflow.api.controller;

import com.gymflow.api.dto.MiMembresiaResponse;
import com.gymflow.api.dto.DatosFacturacionRequest;
import com.gymflow.api.dto.UsuarioResponse;
import com.gymflow.api.service.UsuarioService;
import jakarta.validation.Valid;
import com.gymflow.api.service.MembresiaService;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cliente")
public class ClienteController {
    private final MembresiaService membresias;
    private final UsuarioService usuarios;
    public ClienteController(MembresiaService membresias,UsuarioService usuarios) { this.membresias = membresias; this.usuarios=usuarios; }

    @GetMapping("/panel")
    public Map<String, String> panel() { return Map.of("mensaje", "Area cliente disponible"); }

    @PutMapping("/perfil")
    public UsuarioResponse actualizarPerfil(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DatosFacturacionRequest req){
        return usuarios.actualizarDatos(Long.parseLong(jwt.getSubject()),req);
    }

    @GetMapping("/membresia")
    public MiMembresiaResponse membresia(@AuthenticationPrincipal Jwt jwt) {
        return membresias.miMembresia(Long.parseLong(jwt.getSubject()));
    }
}
