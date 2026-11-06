package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.service.DeporteService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/cliente")
public class DeporteClienteController {
    private final DeporteService deporte;
    public DeporteClienteController(DeporteService deporte){this.deporte=deporte;}
    @GetMapping("/rutinas")
    public Page<AsignacionDeportivaResponse> misRutinas(@AuthenticationPrincipal Jwt jwt,
         @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return deporte.misRutinas(Long.parseLong(jwt.getSubject()),pagina,tamano);
    }
    @GetMapping("/entrenadores")
    public Page<RelacionEntrenadorResponse> entrenadores(@AuthenticationPrincipal Jwt jwt,
         @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano){
        return deporte.entrenadoresCliente(Long.parseLong(jwt.getSubject()),pagina,tamano);
    }
}
