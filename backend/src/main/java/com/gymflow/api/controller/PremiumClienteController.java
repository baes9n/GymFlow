package com.gymflow.api.controller;
import com.gymflow.api.dto.AtencionPremiumResponse;
import com.gymflow.api.service.AtencionPremiumService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/cliente/premium")
public class PremiumClienteController {
 private final AtencionPremiumService service;
 public PremiumClienteController(AtencionPremiumService s){service=s;}
 @GetMapping public List<AtencionPremiumResponse> listar(@AuthenticationPrincipal Jwt jwt){
  return service.delCliente(Long.valueOf(jwt.getSubject()));}
}
