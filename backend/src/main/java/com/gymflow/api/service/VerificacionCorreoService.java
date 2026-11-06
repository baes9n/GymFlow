package com.gymflow.api.service;

import com.gymflow.api.dto.ReenviarVerificacionRequest;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.repository.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerificacionCorreoService {
 private final UsuarioRepository usuarios;
 private final VerificacionCorreoRepository tokens;
 private final CorreoApiService correo;
 private final SecureRandom random=new SecureRandom();
 public VerificacionCorreoService(UsuarioRepository usuarios,VerificacionCorreoRepository tokens,CorreoApiService correo){
  this.usuarios=usuarios;this.tokens=tokens;this.correo=correo;
 }
 private static String hash(String raw){try{
  return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
      .digest(raw.getBytes(StandardCharsets.UTF_8)));
 }catch(Exception e){throw new IllegalStateException(e);}}
 /** Se llama tras confirmar la transacción de creación del usuario. */
 @Transactional
 public void enviarRegistro(Long usuarioId){
  Usuario u=usuarios.bloquearPorId(usuarioId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cuenta no encontrada"));
  if(u.isCorreoVerificado()) return;
  emitir(u);
 }
 /** Respuesta neutra para cuentas inexistentes o ya verificadas. */
 @Transactional
 public void reenviar(ReenviarVerificacionRequest r){
  String address=r.correo().strip().toLowerCase(Locale.ROOT);
  Usuario u=usuarios.findByCorreoIgnoreCase(address).orElse(null);
  if(u==null||u.isCorreoVerificado()||!u.isActivo())return;
  // Una petición de reenvío no debe permitir emitir tokens concurrentes.
  u=usuarios.bloquearPorId(u.getId()).orElseThrow();
  if(u.isCorreoVerificado())return;
  emitir(u);
 }
 private void emitir(Usuario u){
  OffsetDateTime now=OffsetDateTime.now(ZoneOffset.UTC);
  VerificacionCorreo v=tokens.findById(u.getId()).orElse(null);
  if(v!=null&&v.getCreadoEn().isAfter(now.minusMinutes(2)))
   throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"Espera dos minutos antes de reenviar el correo");
  if(v==null)v=new VerificacionCorreo();
  if(v.getVentanaInicio()==null||v.getVentanaInicio().isBefore(now.minusHours(24))){
   v.setVentanaInicio(now);v.setEnviosVentana(0);
  }
  if(v.getEnviosVentana()>=5)
   throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"Has alcanzado el límite diario de reenvíos");
  byte[] bytes=new byte[32];random.nextBytes(bytes);
  String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  v.setUsuarioId(u.getId());v.setTokenHash(hash(token));v.setCreadoEn(now);
  v.setExpiraEn(now.plusHours(24));v.setEnviosVentana(v.getEnviosVentana()+1);
  tokens.saveAndFlush(v);
  correo.enviarVerificacion(u.getCorreo(),u.getNombre(),
        correo.urlPublica("/verificar-cuenta",token));
 }
 @Transactional
 public void confirmar(String raw){
  if(raw==null||!raw.matches("[A-Za-z0-9_-]{40,80}"))
   throw new ApiException(HttpStatus.BAD_REQUEST,"Enlace de verificación inválido");
  VerificacionCorreo v=tokens.buscarPorTokenBloqueado(hash(raw))
     .orElseThrow(()->new ApiException(HttpStatus.BAD_REQUEST,"Enlace inválido o ya utilizado"));
  OffsetDateTime now=OffsetDateTime.now(ZoneOffset.UTC);
  if(!v.getExpiraEn().isAfter(now))
   throw new ApiException(HttpStatus.BAD_REQUEST,"El enlace ha caducado. Solicita otro correo.");
  Usuario u=usuarios.bloquearPorId(v.getUsuarioId())
     .orElseThrow(()->new ApiException(HttpStatus.BAD_REQUEST,"Cuenta no disponible"));
  if(u.isCorreoVerificado()) throw new ApiException(HttpStatus.BAD_REQUEST,"Cuenta ya verificada");
  u.setCorreoVerificado(true);u.invalidarSesiones();usuarios.saveAndFlush(u);
  tokens.delete(v);
 }
}
