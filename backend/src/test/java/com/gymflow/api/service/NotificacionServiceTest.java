package com.gymflow.api.service;

import com.gymflow.api.model.*;
import com.gymflow.api.repository.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificacionServiceTest {
 private final NotificacionRepository repo=mock(NotificacionRepository.class);
 private final NotificacionPreferenciaRepository prefs=mock(NotificacionPreferenciaRepository.class);
 private final UsuarioRepository users=mock(UsuarioRepository.class);
 private final NotificacionService service=new NotificacionService(repo,prefs,users);
 private Usuario usuario(long id){Usuario u=new Usuario();
  try{var f=Usuario.class.getDeclaredField("id");f.setAccessible(true);f.set(u,id);}catch(Exception e){throw new RuntimeException(e);}
  u.setCorreo("cliente@example.org");u.setCorreoVerificado(true);return u;
 }
 @Test void eventoGeneraAvisoYCorreoPendiente(){
  Usuario u=usuario(5);when(users.findById(5L)).thenReturn(Optional.of(u));
  when(prefs.findById(5L)).thenReturn(Optional.empty());
  service.emitir(5L,"RUTINAS","Una rutina","Se asignó una rutina","/sistema/rutinas","asignacion:8");
  var captor=org.mockito.ArgumentCaptor.forClass(Notificacion.class);
  verify(repo).save(captor.capture());
  assertEquals(5L,captor.getValue().getUsuario().getId());
  assertEquals("PENDIENTE",captor.getValue().getEmailEstado());
 }
 @Test void preferenciasApaganCorreoPeroNoBandeja(){
  Usuario u=usuario(6);when(users.findById(6L)).thenReturn(Optional.of(u));
  var p=new NotificacionPreferencia();p.setCorreoActivo(false);
  when(prefs.findById(6L)).thenReturn(Optional.of(p));
  service.emitir(6L,"PAGOS","Pago","Registrado","/sistema/planes","pago:1");
  var captor=org.mockito.ArgumentCaptor.forClass(Notificacion.class);
  verify(repo).save(captor.capture());
  assertEquals("OMITIDO",captor.getValue().getEmailEstado());
  assertNull(captor.getValue().getEmailProximoIntento());
 }
 @Test void noDuplicaEventoDelMismoUsuario(){
  when(users.findById(8L)).thenReturn(Optional.of(usuario(8)));
  when(repo.existsByUsuario_IdAndClaveEvento(8L,"pago:3")).thenReturn(true);
  service.emitir(8L,"PAGOS","Pago","Registrado","/sistema/planes","pago:3");
  verify(repo,never()).save(any());
 }
 @Test void noPermiteLeerAvisoDeOtraCuenta(){
  assertThrows(com.gymflow.api.exception.ApiException.class,()->service.leer(7L,31L));
  verify(repo).findByIdAndUsuario_IdAndOcultaEnIsNull(31L,7L);
  verify(repo,never()).findById(any());
 }
 @Test void marcaComoLeidoSinEliminarHistorial(){
  Notificacion n=new Notificacion();
  when(repo.findByIdAndUsuario_IdAndOcultaEnIsNull(21L,7L)).thenReturn(Optional.of(n));
  var result=service.leer(7L,21L);
  assertNotNull(result.leidaEn());verify(repo).save(n);
 }
 @Test void limitaTamanoPaginacion(){
  assertThrows(com.gymflow.api.exception.ApiException.class,()->service.listar(1L,0,500,"",false));
  verifyNoInteractions(repo);
 }
 @Test void reciboAprobadoSeEnviaAunqueSeDesactivenAvisosInformativos(){
  Usuario u=usuario(9);when(users.findById(9L)).thenReturn(Optional.of(u));
  var p=new NotificacionPreferencia();p.setCorreoActivo(false);
  when(prefs.findById(9L)).thenReturn(Optional.of(p));
  service.emitir(9L,"PAGOS","Pago registrado","Comprobante disponible","/sistema/planes?pago=77","comprobante-pago:77");
  var captor=org.mockito.ArgumentCaptor.forClass(Notificacion.class);
  verify(repo).save(captor.capture());
  assertEquals("PENDIENTE",captor.getValue().getEmailEstado());
 }
}
