package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.service.SeguimientoService;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/entrenador/clientes/{clienteId}")
public class SeguimientoEntrenadorController {
    private final SeguimientoService seguimiento;
    public SeguimientoEntrenadorController(SeguimientoService seguimiento){this.seguimiento=seguimiento;}
    @GetMapping("/sesiones")
    public Page<SesionResponse> sesiones(@AuthenticationPrincipal Jwt jwt,@PathVariable Long clienteId,
            @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return seguimiento.sesionesEntrenador(Long.parseLong(jwt.getSubject()),clienteId,pagina,tamano);
    }
    @GetMapping("/sesiones/{sesionId}/detalle")
    public DetalleSesionResponse detalle(@AuthenticationPrincipal Jwt jwt,
        @PathVariable Long clienteId,@PathVariable Long sesionId){
        return seguimiento.detalleEntrenador(Long.parseLong(jwt.getSubject()),clienteId,sesionId);
    }
    @GetMapping("/progreso/ejercicios/{ejercicioId}")
    public List<PuntoProgresoResponse> progreso(@AuthenticationPrincipal Jwt jwt,
            @PathVariable Long clienteId,@PathVariable Long ejercicioId,
            @RequestParam(defaultValue="50") int limite){
        return seguimiento.progresoEntrenador(Long.parseLong(jwt.getSubject()),clienteId,ejercicioId,limite);
    }
}
