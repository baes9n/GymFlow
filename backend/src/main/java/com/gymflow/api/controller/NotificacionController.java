package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.service.NotificacionService;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/notificaciones")
public class NotificacionController {
 private final NotificacionService avisos;
 public NotificacionController(NotificacionService avisos){this.avisos=avisos;}
 private static Long id(Jwt jwt){return Long.parseLong(jwt.getSubject());}
 @GetMapping public Page<NotificacionResponse> listar(@AuthenticationPrincipal Jwt jwt,
  @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="20") int tamano,
  @RequestParam(defaultValue="") String tipo,@RequestParam(defaultValue="false") boolean noLeidas){
  return avisos.listar(id(jwt),pagina,tamano,tipo,noLeidas);
 }
 @GetMapping("/contador") public Map<String,Long> contador(@AuthenticationPrincipal Jwt jwt){return Map.of("sinLeer",avisos.sinLeer(id(jwt)));}
 @PatchMapping("/{id}/leer") public NotificacionResponse leer(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return avisos.leer(id(jwt),id);}
 @PatchMapping("/leer-todas") public Map<String,Integer> leerTodas(@AuthenticationPrincipal Jwt jwt){return Map.of("actualizadas",avisos.leerTodas(id(jwt)));}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
 public void ocultar(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){avisos.ocultar(id(jwt),id);}
 @GetMapping("/preferencias") public NotificacionPreferenciasRequest preferencias(@AuthenticationPrincipal Jwt jwt){return avisos.preferencias(id(jwt));}
 @PutMapping("/preferencias") public NotificacionPreferenciasRequest preferencias(@AuthenticationPrincipal Jwt jwt,@RequestBody NotificacionPreferenciasRequest d){return avisos.guardarPreferencias(id(jwt),d);}
}
