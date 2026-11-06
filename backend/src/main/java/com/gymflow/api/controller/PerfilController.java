package com.gymflow.api.controller;
import com.gymflow.api.dto.*;
import com.gymflow.api.model.FotoPerfil;
import com.gymflow.api.service.PerfilService;
import com.gymflow.api.service.UsuarioService;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController
public class PerfilController {
 private final PerfilService perfiles;private final UsuarioService usuarios;
 public PerfilController(PerfilService perfiles,UsuarioService usuarios){this.perfiles=perfiles;this.usuarios=usuarios;}
 @PutMapping("/api/perfil")
 public UsuarioResponse editar(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody ActualizarPerfilRequest r){
  return usuarios.actualizarMiPerfil(Long.parseLong(jwt.getSubject()),r);}
 @PutMapping(value="/api/perfil/foto",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 public UsuarioResponse foto(@AuthenticationPrincipal Jwt jwt,@RequestParam("archivo") MultipartFile archivo){
  return perfiles.foto(Long.parseLong(jwt.getSubject()),archivo);}
 @DeleteMapping("/api/perfil/foto")
 public UsuarioResponse quitar(@AuthenticationPrincipal Jwt jwt){return perfiles.quitarFoto(Long.parseLong(jwt.getSubject()));}
 @PutMapping("/api/perfil/password")
 public ResponseEntity<Void> password(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody CambiarPasswordRequest r){
  perfiles.cambiarPassword(Long.parseLong(jwt.getSubject()),r);return ResponseEntity.noContent().build();}
 @PostMapping("/api/perfil/correo")
 public Map<String,String> solicitar(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody SolicitarCorreoRequest r){
  perfiles.solicitarCorreo(Long.parseLong(jwt.getSubject()),r);
  return Map.of("mensaje","Revisa tu nuevo correo para confirmar el cambio");}
 @PostMapping("/api/auth/correo/confirmar")
 public Map<String,String> confirmar(@Valid @RequestBody ConfirmarCorreoRequest r){
  perfiles.confirmarCorreo(r.token());return Map.of("mensaje","Correo confirmado. Inicia sesión nuevamente");}
 @GetMapping("/api/public/avatar/{token}")
 public ResponseEntity<byte[]> avatar(@PathVariable String token){
  if(!token.matches("[a-f0-9-]{36}")) return ResponseEntity.notFound().build();
  FotoPerfil f=perfiles.fotoPublica(token);
  return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
   .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
   .header("X-Content-Type-Options","nosniff").body(f.getContenido());
 }
}
