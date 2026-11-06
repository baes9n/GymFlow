package com.gymflow.api.controller;
import com.gymflow.api.dto.RelacionEntrenadorResponse;
import com.gymflow.api.service.DeporteService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/admin/entrenadores")
public class RelacionEntrenadoresAdminController {
    private final DeporteService deportes;
    public RelacionEntrenadoresAdminController(DeporteService deportes){this.deportes=deportes;}
    @PostMapping("/{entrenadorId}/clientes/{clienteId}")
    public ResponseEntity<RelacionEntrenadorResponse> vincular(@PathVariable Long entrenadorId,@PathVariable Long clienteId){
        return ResponseEntity.status(HttpStatus.CREATED).body(deportes.vincular(entrenadorId,clienteId));
    }
    @DeleteMapping("/{entrenadorId}/clientes/{clienteId}")
    public RelacionEntrenadorResponse desvincular(@PathVariable Long entrenadorId,@PathVariable Long clienteId){
        return deportes.desvincular(entrenadorId,clienteId);
    }
    @GetMapping("/{entrenadorId}/clientes")
    public Page<RelacionEntrenadorResponse> clientes(@PathVariable Long entrenadorId,
           @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return deportes.clientesEntrenador(entrenadorId,pagina,tamano);
    }
}
