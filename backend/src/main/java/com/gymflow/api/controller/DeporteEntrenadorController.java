package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.service.DeporteService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/entrenador")
public class DeporteEntrenadorController {
    private final DeporteService deporte;
    public DeporteEntrenadorController(DeporteService deporte){this.deporte=deporte;}
    private static Long id(Jwt jwt){return Long.parseLong(jwt.getSubject());}
    @GetMapping("/clientes")
    public Page<RelacionEntrenadorResponse> misClientes(@AuthenticationPrincipal Jwt jwt,
         @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return deporte.clientesEntrenador(id(jwt),pagina,tamano);
    }
    @PostMapping("/ejercicios")
    public ResponseEntity<EjercicioResponse> crearEjercicio(@Valid @RequestBody EjercicioRequest req,@AuthenticationPrincipal Jwt jwt){
        return ResponseEntity.status(HttpStatus.CREATED).body(deporte.crearEjercicio(req,id(jwt)));
    }
    @PatchMapping("/ejercicios/{ejercicioId}/video")
    public EjercicioResponse video(@PathVariable Long ejercicioId,@RequestBody java.util.Map<String,String> body,
        @AuthenticationPrincipal Jwt jwt){
        return deporte.actualizarVideo(ejercicioId,body.get("videoUrl"),id(jwt));
    }
    @GetMapping("/ejercicios")
    public Page<EjercicioResponse> ejercicios(@RequestParam(defaultValue="") String buscar,
       @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return deporte.listarEjercicios(buscar,pagina,tamano);
    }
    @PostMapping("/rutinas")
    public ResponseEntity<RutinaResponse> crearRutina(@Valid @RequestBody RutinaRequest req,@AuthenticationPrincipal Jwt jwt){
        return ResponseEntity.status(HttpStatus.CREATED).body(deporte.crearRutina(req,id(jwt)));
    }
    @PutMapping("/rutinas/{rutinaId}")
    public RutinaResponse editarRutina(@PathVariable Long rutinaId,@Valid @RequestBody RutinaRequest req,
        @AuthenticationPrincipal Jwt jwt){
        return deporte.actualizarRutina(rutinaId,id(jwt),req);
    }
    @DeleteMapping("/rutinas/{rutinaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarRutina(@PathVariable Long rutinaId,@AuthenticationPrincipal Jwt jwt){
        deporte.eliminarRutina(rutinaId,id(jwt));
    }
    @GetMapping("/rutinas")
    public Page<RutinaResponse> rutinas(@AuthenticationPrincipal Jwt jwt,
       @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return deporte.listarRutinas(id(jwt),pagina,tamano);
    }
    @GetMapping("/rutinas/{rutinaId}")
    public RutinaResponse detalle(@PathVariable Long rutinaId,@AuthenticationPrincipal Jwt jwt){
        return deporte.obtenerRutina(rutinaId,id(jwt));
    }
    @PatchMapping("/rutinas/{rutinaId}/archivar")
    public RutinaResponse archivar(@PathVariable Long rutinaId,@AuthenticationPrincipal Jwt jwt){
        return deporte.archivarRutina(rutinaId,id(jwt));
    }
    @PatchMapping("/rutinas/{rutinaId}/reactivar")
    public RutinaResponse reactivar(@PathVariable Long rutinaId,@AuthenticationPrincipal Jwt jwt){
        return deporte.reactivarRutina(rutinaId,id(jwt));
    }
    @PostMapping("/rutinas/{rutinaId}/asignaciones")
    public ResponseEntity<AsignacionDeportivaResponse> asignar(@PathVariable Long rutinaId,
      @Valid @RequestBody AsignarRutinaRequest req,@AuthenticationPrincipal Jwt jwt){
        return ResponseEntity.status(HttpStatus.CREATED).body(deporte.asignarRutina(rutinaId,req.clienteId(),id(jwt)));
    }
    @PatchMapping("/rutinas/{rutinaId}/asignaciones/{asignacionId}/cancelar")
    public AsignacionDeportivaResponse cancelarAsignacion(@PathVariable Long rutinaId,
      @PathVariable Long asignacionId,@AuthenticationPrincipal Jwt jwt){
        return deporte.cancelarAsignacion(rutinaId,asignacionId,id(jwt));
    }
    @GetMapping("/rutinas/{rutinaId}/asignaciones")
    public Page<AsignacionDeportivaResponse> asignaciones(@PathVariable Long rutinaId,@AuthenticationPrincipal Jwt jwt,
       @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return deporte.asignacionesRutina(id(jwt),rutinaId,pagina,tamano);
    }
}
