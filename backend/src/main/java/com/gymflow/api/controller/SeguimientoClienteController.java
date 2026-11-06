package com.gymflow.api.controller;

import com.gymflow.api.dto.*;
import com.gymflow.api.service.SeguimientoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cliente")
public class SeguimientoClienteController {
    private final SeguimientoService seguimiento;
    public SeguimientoClienteController(SeguimientoService seguimiento){this.seguimiento=seguimiento;}
    private static Long id(Jwt jwt){return Long.parseLong(jwt.getSubject());}

    @GetMapping("/entrenamientos/acceso")
    public AccesoEntrenamientoResponse acceso(@AuthenticationPrincipal Jwt jwt){
        return seguimiento.estadoAcceso(id(jwt));
    }
    @GetMapping("/entrenamientos/sesiones/{sesionId}/detalle")
    public DetalleSesionResponse detalleCompleto(@AuthenticationPrincipal Jwt jwt,@PathVariable Long sesionId){
        return seguimiento.detalleSesion(id(jwt),sesionId);
    }
    @PostMapping("/entrenamientos/sesiones")
    public ResponseEntity<SesionResponse> iniciar(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody IniciarSesionRequest req){
        return ResponseEntity.status(HttpStatus.CREATED).body(seguimiento.iniciar(id(jwt),req));
    }
    @GetMapping("/entrenamientos/sesiones")
    public Page<SesionResponse> sesiones(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return seguimiento.misSesiones(id(jwt),pagina,tamano);
    }
    @GetMapping("/entrenamientos/sesiones/{sesionId}")
    public SesionResponse detalle(@AuthenticationPrincipal Jwt jwt,@PathVariable Long sesionId){
        return seguimiento.ver(id(jwt),sesionId);
    }
    @PostMapping("/entrenamientos/sesiones/{sesionId}/series")
    public ResponseEntity<SerieRealizadaResponse> serie(@AuthenticationPrincipal Jwt jwt,
            @PathVariable Long sesionId,@Valid @RequestBody SerieRealizadaRequest req){
        return ResponseEntity.status(HttpStatus.CREATED).body(seguimiento.agregarSerie(id(jwt),sesionId,req));
    }
    @PatchMapping("/entrenamientos/sesiones/{sesionId}/finalizar-plan")
    public SesionResponse finalizarPlan(@AuthenticationPrincipal Jwt jwt,@PathVariable Long sesionId,
            @Valid @RequestBody FinalizarPlanRequest req){
        return seguimiento.finalizarSegunPlan(id(jwt),sesionId,req);
    }
    @PatchMapping("/entrenamientos/sesiones/{sesionId}/finalizar")
    public SesionResponse finalizar(@AuthenticationPrincipal Jwt jwt,@PathVariable Long sesionId,
            @Valid @RequestBody(required=false) FinalizarSesionRequest req){
        return seguimiento.finalizar(id(jwt),sesionId,req);
    }
    @PatchMapping("/entrenamientos/sesiones/{sesionId}/cancelar")
    public SesionResponse cancelar(@AuthenticationPrincipal Jwt jwt,@PathVariable Long sesionId){
        return seguimiento.cancelar(id(jwt),sesionId);
    }
    @GetMapping("/entrenamientos/resumen")
    public ResumenEntrenamientoResponse resumen(@AuthenticationPrincipal Jwt jwt){
        return seguimiento.resumen(id(jwt));
    }
    @GetMapping("/progreso/ejercicios/{ejercicioId}")
    public List<PuntoProgresoResponse> progreso(@AuthenticationPrincipal Jwt jwt,@PathVariable Long ejercicioId,
            @RequestParam(defaultValue="50") int limite){
        return seguimiento.progreso(id(jwt),ejercicioId,limite);
    }
    @PostMapping("/progreso/medidas")
    public ResponseEntity<MedidaCorporalResponse> medida(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MedidaCorporalRequest req){
        return ResponseEntity.status(HttpStatus.CREATED).body(seguimiento.registrarMedida(id(jwt),req));
    }
    @GetMapping("/progreso/medidas")
    public Page<MedidaCorporalResponse> medidas(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return seguimiento.misMedidas(id(jwt),pagina,tamano);
    }
}
