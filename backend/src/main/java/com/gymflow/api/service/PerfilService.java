package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.repository.*;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PerfilService {
 private final UsuarioRepository usuarios;
 private final FotoPerfilRepository fotos;
 private final CambioCorreoRepository cambios;
 private final RecuperacionPasswordRepository recuperaciones;
 private final PasswordEncoder encoder;
 private final CorreoApiService mail;
 private final SecureRandom secure=new SecureRandom();
 public PerfilService(UsuarioRepository usuarios, FotoPerfilRepository fotos, CambioCorreoRepository cambios,
  PasswordEncoder encoder,CorreoApiService mail,
  RecuperacionPasswordRepository recuperaciones) {
  this.usuarios=usuarios;this.fotos=fotos;this.cambios=cambios;this.encoder=encoder;
  this.mail=mail;this.recuperaciones=recuperaciones;
 }
 private Usuario activo(Long id) {return usuarios.findById(id).filter(Usuario::isActivo)
     .orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Cuenta no disponible"));}
 @Transactional
 public void cambiarPassword(Long id,CambiarPasswordRequest req){
  Usuario u=activo(id);
  if(!encoder.matches(req.actual(),u.getPasswordHash()))
   throw new ApiException(HttpStatus.BAD_REQUEST,"La contraseña actual es incorrecta");
  if(encoder.matches(req.nueva(),u.getPasswordHash()))
   throw new ApiException(HttpStatus.BAD_REQUEST,"Utiliza una contraseña diferente");
  u.setPasswordHash(encoder.encode(req.nueva()));u.invalidarSesiones();usuarios.saveAndFlush(u);
  recuperaciones.deleteById(u.getId());
 }
 @Transactional
 public UsuarioResponse foto(Long id,MultipartFile archivo){
  if(archivo==null||archivo.isEmpty()||archivo.getSize()>2_000_000)
   throw new ApiException(HttpStatus.BAD_REQUEST,"Selecciona una imagen JPG o PNG de máximo 2 MB");
  try {
   byte[] original=archivo.getBytes();
   // No fiarse del MIME declarado por el navegador.
   boolean png=original.length>=8 && (original[0]&255)==137 && original[1]==80 && original[2]==78 && original[3]==71;
   boolean jpg=original.length>=3 && (original[0]&255)==255 && (original[1]&255)==216 && (original[2]&255)==255;
   if(!png&&!jpg)throw new IllegalArgumentException("Formato no permitido");
   BufferedImage decoded=ImageIO.read(new ByteArrayInputStream(original));
   if(decoded==null||decoded.getWidth()>3000||decoded.getHeight()>3000||decoded.getWidth()<32||decoded.getHeight()<32)
    throw new IllegalArgumentException("Dimensiones de imagen no permitidas");
   int side=256;
   BufferedImage result=new BufferedImage(side,side,BufferedImage.TYPE_INT_RGB);
   Graphics2D g=result.createGraphics();
   g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
   g.setColor(java.awt.Color.WHITE);g.fillRect(0,0,side,side);
   int w=decoded.getWidth(),h=decoded.getHeight();
   int target=Math.min(w,h);int x=(w-target)/2,y=(h-target)/2;
   g.drawImage(decoded,0,0,side,side,x,y,x+target,y+target,null);g.dispose();
   ByteArrayOutputStream out=new ByteArrayOutputStream();ImageIO.write(result,"jpg",out);
   Usuario u=activo(id);
   FotoPerfil foto=fotos.findById(id).orElseGet(FotoPerfil::new);
   String token=UUID.randomUUID().toString();
   foto.setUsuarioId(id);foto.setToken(token);foto.setFormato("image/jpeg");foto.setContenido(out.toByteArray());
   foto.setActualizadoEn(OffsetDateTime.now(ZoneOffset.UTC));fotos.saveAndFlush(foto);
   u.setFotoToken(token);return UsuarioResponse.de(usuarios.saveAndFlush(u));
  }catch(IllegalArgumentException e){throw new ApiException(HttpStatus.BAD_REQUEST,e.getMessage());}
   catch(Exception e){throw new ApiException(HttpStatus.BAD_REQUEST,"No se pudo procesar la imagen");}
 }
 @Transactional
 public UsuarioResponse quitarFoto(Long id){Usuario u=activo(id);fotos.deleteById(id);
  fotos.flush();u.setFotoToken(null);return UsuarioResponse.de(usuarios.saveAndFlush(u));}
 @Transactional(readOnly=true)
 public FotoPerfil fotoPublica(String token){
  return fotos.findByToken(token).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Foto no disponible"));
 }
 private static String sha256(String s){try{
   return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
      .digest(s.getBytes(StandardCharsets.UTF_8)));
  }catch(Exception e){throw new IllegalStateException(e);}}
 @Transactional
 public void solicitarCorreo(Long id,SolicitarCorreoRequest req){
  Usuario u=activo(id);String nuevo=req.nuevoCorreo().strip().toLowerCase(Locale.ROOT);
  if(!encoder.matches(req.password(),u.getPasswordHash()))
   throw new ApiException(HttpStatus.BAD_REQUEST,"La contraseña actual es incorrecta");
  if(nuevo.equals(u.getCorreo())||usuarios.existsByCorreoIgnoreCase(nuevo))
   throw new ApiException(HttpStatus.CONFLICT,"El correo no está disponible");
  if(!mail.configurado())
   throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Configura el servicio de correo HTTPS");
  CambioCorreo prev=cambios.findById(id).orElse(null);
  if(prev!=null&&prev.getCreadoEn().isAfter(OffsetDateTime.now(ZoneOffset.UTC).minusMinutes(2)))
   throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"Espera dos minutos antes de solicitar otro enlace");
  byte[] bytes=new byte[32];secure.nextBytes(bytes);
  String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  CambioCorreo c=prev==null?new CambioCorreo():prev;
  c.setUsuarioId(id);c.setCorreoNuevo(nuevo);c.setTokenHash(sha256(token));
  c.setCreadoEn(OffsetDateTime.now(ZoneOffset.UTC));c.setExpiraEn(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(20));
  cambios.saveAndFlush(c);
  mail.enviarCambio(nuevo,mail.urlPublica("/confirmar-correo",token));
 }
 @Transactional
 public void confirmarCorreo(String token){
  CambioCorreo c=cambios.findByTokenHashLocked(sha256(token)).orElseThrow(()->
    new ApiException(HttpStatus.BAD_REQUEST,"Enlace inválido o ya utilizado"));
  if(c.getExpiraEn().isBefore(OffsetDateTime.now(ZoneOffset.UTC)))
   throw new ApiException(HttpStatus.BAD_REQUEST,"El enlace ha caducado");
  Usuario u=usuarios.bloquearPorId(c.getUsuarioId()).filter(Usuario::isActivo).orElseThrow(()->
    new ApiException(HttpStatus.BAD_REQUEST,"Cuenta no disponible"));
  if(usuarios.existsByCorreoIgnoreCase(c.getCorreoNuevo()))
   throw new ApiException(HttpStatus.CONFLICT,"Este correo ya está registrado");
  u.setCorreo(c.getCorreoNuevo());u.invalidarSesiones();usuarios.saveAndFlush(u);
  recuperaciones.deleteById(u.getId()); // Un enlace enviado al correo antiguo no debe seguir vigente.
  cambios.delete(c);
 }
}
