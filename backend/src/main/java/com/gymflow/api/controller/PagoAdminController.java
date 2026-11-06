package com.gymflow.api.controller;

import com.gymflow.api.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import com.gymflow.api.service.PagoService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/pagos")
public class PagoAdminController {
    private final PagoService service;
    private final com.gymflow.api.service.CotizadorCambioService cotizador;
    public PagoAdminController(PagoService service,com.gymflow.api.service.CotizadorCambioService cotizador)
      {this.service=service;this.cotizador=cotizador;}

    @GetMapping("/cotizar")
    public CotizacionCambioResponse cotizar(@RequestParam Long clienteId,
        @RequestParam Long planId,@RequestParam(defaultValue="1") Integer periodoMeses,
        @RequestParam(required=false) com.gymflow.api.model.enums.ModalidadCambio modalidadCambio){
        return cotizador.consultar(clienteId,planId,periodoMeses,modalidadCambio);
    }

    @PostMapping("/efectivo")
    public ResponseEntity<ResultadoCheckout> efectivo(@AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody PagoEfectivoRequest request) {
        ResultadoCheckout r = service.cobrarEfectivo(Long.parseLong(jwt.getSubject()), request);
        return ResponseEntity.status(r.reutilizada() ? HttpStatus.OK : HttpStatus.CREATED).body(r);
    }

    @GetMapping("/resumen")
    public ResumenCajaResponse resumen() { return service.resumenCaja(); }

    @GetMapping("/{id}")
    public PagoResponse detalle(@PathVariable Long id) { return service.administrativo(id); }

    @GetMapping("/{id}/comprobante")
    public ComprobanteDemoResponse comprobante(@PathVariable Long id) {
        return service.comprobanteAdmin(id);
    }

    @GetMapping
    public Page<PagoResponse> listar(@RequestParam(required = false) Long clienteId,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamano) {
        return service.todos(clienteId, pagina, tamano);
    }
}
