package com.gymflow.api.controller;
import com.gymflow.api.dto.CredencialQrResponse;
import com.gymflow.api.service.AccesoQrService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/cliente/acceso")
public class AccesoQrClienteController {
 private final AccesoQrService service;
 public AccesoQrClienteController(AccesoQrService service){this.service=service;}
 @PostMapping("/qr")
 public ResponseEntity<CredencialQrResponse> qr(@AuthenticationPrincipal Jwt jwt){
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
       .body(service.crearCredencial(Long.parseLong(jwt.getSubject())));
 }
}
