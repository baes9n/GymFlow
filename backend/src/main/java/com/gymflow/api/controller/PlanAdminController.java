package com.gymflow.api.controller;

import com.gymflow.api.dto.*;
import com.gymflow.api.service.PlanService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/planes")
public class PlanAdminController {
    private final PlanService service;
    public PlanAdminController(PlanService service) { this.service = service; }

    @GetMapping
    public Page<PlanResponse> listar(@RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamano,
            @RequestParam(defaultValue = "") String buscar) {
        return service.listar(false, buscar, pagina, tamano);
    }

    @GetMapping("/anteriores")
    public Page<PlanResponse> anteriores(@RequestParam(defaultValue="") String buscar,
        @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="20") int tamano){
        return service.anteriores(buscar,pagina,tamano);
    }

    @GetMapping("/niveles")
    public java.util.List<PlanResponse> niveles() {return service.niveles(false);}

    @GetMapping("/{id}")
    public PlanResponse obtener(@PathVariable Long id) { return service.obtener(id, false); }

    @PostMapping
    public ResponseEntity<PlanResponse> crear(@Valid @RequestBody PlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request));
    }

    @PutMapping("/{id}")
    public PlanResponse actualizar(@PathVariable Long id, @Valid @RequestBody PlanRequest request) {
        return service.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    public PlanResponse estado(@PathVariable Long id, @Valid @RequestBody EstadoPlanRequest request) {
        return service.cambiarEstado(id, request);
    }
}
