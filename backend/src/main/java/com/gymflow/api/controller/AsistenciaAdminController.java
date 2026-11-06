package com.gymflow.api.controller;

import com.gymflow.api.dto.AsistenciaResponse;
import com.gymflow.api.dto.RegistrarAsistenciaRequest;
import com.gymflow.api.dto.ResumenAsistenciaDiariaResponse;
import com.gymflow.api.service.AsistenciaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/asistencias")
public class AsistenciaAdminController {
    private final AsistenciaService servicio;

    public AsistenciaAdminController(AsistenciaService servicio) { this.servicio = servicio; }

    @PostMapping
    public ResponseEntity<AsistenciaResponse> registrar(@Valid @RequestBody RegistrarAsistenciaRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(servicio.registrar(req, Long.parseLong(jwt.getSubject())));
    }

    @GetMapping
    public Page<AsistenciaResponse> listar(
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamano) {
        return servicio.listarAdmin(clienteId, desde, hasta, pagina, tamano);
    }

    @GetMapping("/resumen")
    public ResumenAsistenciaDiariaResponse resumen(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return servicio.resumenDiario(fecha);
    }
}
