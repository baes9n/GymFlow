package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.service.AlimentacionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
public class AlimentacionController {
 private final AlimentacionService service;
 public AlimentacionController(AlimentacionService service){this.service=service;}
 @GetMapping("/api/cliente/alimentacion")
 public List<PlanAlimentarioResponse> cliente(@AuthenticationPrincipal Jwt jwt){
  return service.verCliente(Long.valueOf(jwt.getSubject()));}
 @GetMapping("/api/entrenador/clientes/{id}/alimentacion")
 public List<PlanAlimentarioResponse> entrenador(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){
  return service.verEntrenador(Long.valueOf(jwt.getSubject()),id);}
 @PutMapping("/api/entrenador/clientes/{id}/alimentacion/{planId}")
 public PlanAlimentarioResponse editar(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,
  @PathVariable Long planId,@Valid @RequestBody PlanAlimentarioRequest req){
  return service.actualizar(Long.valueOf(jwt.getSubject()),id,planId,req);
 }
 @DeleteMapping("/api/entrenador/clientes/{id}/alimentacion/{planId}")
 @ResponseStatus(HttpStatus.NO_CONTENT)
 public void eliminar(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@PathVariable Long planId){
  service.eliminar(Long.valueOf(jwt.getSubject()),id,planId);
 }
 @PostMapping("/api/entrenador/clientes/{id}/alimentacion")
 public ResponseEntity<PlanAlimentarioResponse> publicar(@AuthenticationPrincipal Jwt jwt,
  @PathVariable Long id,@Valid @RequestBody PlanAlimentarioRequest req){
  return ResponseEntity.status(HttpStatus.CREATED).body(service.publicar(Long.valueOf(jwt.getSubject()),id,req));}
}
