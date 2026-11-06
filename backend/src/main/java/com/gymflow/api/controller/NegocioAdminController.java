package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.service.NegocioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/negocio")
public class NegocioAdminController {
 private final NegocioService service;
 public NegocioAdminController(NegocioService service){this.service=service;}
 @GetMapping public NegocioResponse ver(){return service.ver();}
 @PutMapping public NegocioResponse guardar(@Valid @RequestBody NegocioRequest req){return service.guardar(req);}
}
