package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.service.AccesoQrService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/acceso")
public class AccesoQrTerminalController {
 private final AccesoQrService service;
 public AccesoQrTerminalController(AccesoQrService service){this.service=service;}
 @PostMapping("/registrar") public ResponseEntity<ResultadoAccesoQr> registrar(
      @RequestHeader(value="X-Terminal-Key",required=false) String clave,@Valid @RequestBody LecturaQrRequest req){
   return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.registrar(clave,req));
 }
}
