package com.gymflow.api.controller;

import com.gymflow.api.dto.MembresiaResponse;
import com.gymflow.api.dto.MembresiaClienteResponse;
import com.gymflow.api.service.MembresiaService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/membresias")
public class MembresiaAdminController {
    private final MembresiaService service;
    public MembresiaAdminController(MembresiaService service) { this.service = service; }

    @GetMapping("/vigentes")
    public Page<MembresiaClienteResponse> clientesVigentes(
            @RequestParam(required=false) String nivel,@RequestParam(defaultValue="") String buscar,
            @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="20") int tamano){
        return service.clientesVigentes(nivel,buscar,pagina,tamano);
    }

    @GetMapping("/resumen")
    public java.util.Map<String,Long> resumen(){return service.resumen();}

    @GetMapping
    public Page<MembresiaResponse> listar(@RequestParam(required = false) Long clienteId,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamano) {
        return service.listar(clienteId, pagina, tamano);
    }
}
