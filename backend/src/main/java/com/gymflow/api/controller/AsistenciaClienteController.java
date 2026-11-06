package com.gymflow.api.controller;

import com.gymflow.api.dto.AsistenciaResponse;
import com.gymflow.api.dto.ResumenAsistenciaClienteResponse;
import com.gymflow.api.service.AsistenciaService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cliente/asistencias")
public class AsistenciaClienteController {
    private final AsistenciaService servicio;

    public AsistenciaClienteController(AsistenciaService servicio) { this.servicio = servicio; }

    @GetMapping
    public Page<AsistenciaResponse> mias(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamano) {
        return servicio.listarCliente(Long.parseLong(jwt.getSubject()), pagina, tamano);
    }

    @GetMapping("/resumen")
    public ResumenAsistenciaClienteResponse resumen(@AuthenticationPrincipal Jwt jwt) {
        return servicio.resumenCliente(Long.parseLong(jwt.getSubject()));
    }
}
