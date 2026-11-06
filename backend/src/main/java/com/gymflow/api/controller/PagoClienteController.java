package com.gymflow.api.controller;

import com.gymflow.api.dto.*;
import com.gymflow.api.service.PagoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cliente/pagos")
public class PagoClienteController {
    private final PagoService service;
    private final com.gymflow.api.service.CotizadorCambioService cotizador;
    public PagoClienteController(PagoService service, com.gymflow.api.service.CotizadorCambioService cotizador)
      {this.service=service;this.cotizador=cotizador;}

    @GetMapping("/cotizar")
    public CotizacionCambioResponse cotizar(@AuthenticationPrincipal Jwt jwt,
        @RequestParam Long planId,@RequestParam(defaultValue="1") Integer periodoMeses,
        @RequestParam(required=false) com.gymflow.api.model.enums.ModalidadCambio modalidadCambio) {
        return cotizador.consultar(Long.parseLong(jwt.getSubject()),planId,periodoMeses,modalidadCambio);
    }

    @PostMapping("/simular")
    public ResponseEntity<ResultadoCheckout> simular(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PagoSimuladoRequest request) {
        ResultadoCheckout resultado = service.procesar(Long.parseLong(jwt.getSubject()), request);
        return ResponseEntity.status(resultado.reutilizada() ? HttpStatus.OK : HttpStatus.CREATED)
                .body(resultado);
    }

    @PostMapping("/tarjeta-prueba")
    public ResponseEntity<ResultadoCheckout> tarjeta(
        @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PagoTarjetaPruebaRequest request) {
        var resultado = service.procesarTarjeta(Long.parseLong(jwt.getSubject()), request);
        return ResponseEntity.status(resultado.reutilizada() ? HttpStatus.OK : HttpStatus.CREATED)
            .body(resultado);
    }

    @GetMapping
    public Page<PagoResponse> historial(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamano) {
        return service.propios(Long.parseLong(jwt.getSubject()), pagina, tamano);
    }

    @GetMapping("/{id}")
    public PagoResponse detalle(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.propio(Long.parseLong(jwt.getSubject()), id);
    }

    @GetMapping("/{id}/comprobante")
    public ComprobanteDemoResponse comprobante(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.comprobante(Long.parseLong(jwt.getSubject()), id);
    }
}
