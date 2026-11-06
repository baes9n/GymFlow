package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.service.AccesoQrService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/acceso/terminales")
public class AccesoQrAdminController {
 private final AccesoQrService service;
 public AccesoQrAdminController(AccesoQrService service){this.service=service;}
 @GetMapping public List<TerminalAccesoResponse> listar(){return service.listarTerminales();}
 @PostMapping public ResponseEntity<TerminalCreadaResponse> crear(@Valid @RequestBody CrearTerminalRequest req){
  return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(service.crearTerminal(req));
 }
 @PatchMapping("/{id}/revocar") public TerminalAccesoResponse revocar(@PathVariable Long id){return service.revocarTerminal(id);}
}
