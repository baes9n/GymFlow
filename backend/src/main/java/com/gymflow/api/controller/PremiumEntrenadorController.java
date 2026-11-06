package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.service.AtencionPremiumService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/entrenador/clientes/{clienteId}/premium")
public class PremiumEntrenadorController {
 private final AtencionPremiumService service;
 public PremiumEntrenadorController(AtencionPremiumService s){service=s;}
 @GetMapping("/beneficios") public java.util.Map<String,String> beneficios(@AuthenticationPrincipal Jwt jwt,@PathVariable Long clienteId){
  return java.util.Map.of("nivel",service.nivelAsignado(Long.valueOf(jwt.getSubject()),clienteId).name());}
 @GetMapping public List<AtencionPremiumResponse> listar(@AuthenticationPrincipal Jwt jwt,@PathVariable Long clienteId){
  return service.delEntrenador(Long.valueOf(jwt.getSubject()),clienteId);}
 @PostMapping("/evaluaciones") public ResponseEntity<AtencionPremiumResponse> evaluar(
  @AuthenticationPrincipal Jwt jwt,@PathVariable Long clienteId,@Valid @RequestBody AtencionPremiumRequest req){
  return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(Long.valueOf(jwt.getSubject()),clienteId,"EVALUACION",req));}
}
