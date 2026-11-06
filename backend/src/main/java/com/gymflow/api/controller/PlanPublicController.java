package com.gymflow.api.controller;

import com.gymflow.api.dto.PlanResponse;
import com.gymflow.api.dto.CotizacionMembresia;
import com.gymflow.api.service.PlanService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/planes")
public class PlanPublicController {
    private final PlanService service;
    public PlanPublicController(PlanService service) { this.service = service; }

    @GetMapping
    public Page<PlanResponse> listar(@RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamano,
            @RequestParam(defaultValue = "") String buscar) {
        return service.listar(true, buscar, pagina, tamano);
    }

    @GetMapping("/niveles")
    public java.util.List<PlanResponse> niveles() {return service.niveles(true);}

    @GetMapping("/{id}/cotizacion")
    public CotizacionMembresia cotizar(@PathVariable Long id, @RequestParam(defaultValue = "1") int meses) {
        return service.cotizar(id, meses);
    }

    @GetMapping("/{id}")
    public PlanResponse obtener(@PathVariable Long id) { return service.obtener(id, true); }
}
