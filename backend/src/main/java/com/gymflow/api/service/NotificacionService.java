package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.repository.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacionService {
 private final NotificacionRepository avisos;
 private final NotificacionPreferenciaRepository preferencias;
 private final UsuarioRepository usuarios;
 public NotificacionService(NotificacionRepository avisos,NotificacionPreferenciaRepository preferencias,UsuarioRepository usuarios){
  this.avisos=avisos;this.preferencias=preferencias;this.usuarios=usuarios;
 }
 public static final java.util.Set<String> TIPOS=java.util.Set.of("RUTINAS","ALIMENTACION","PAGOS","MEMBRESIAS","ENTRENADORES","CITAS");
 private static OffsetDateTime ahora(){return OffsetDateTime.now(ZoneOffset.UTC);}
 /** Se llama dentro de la transacción de negocio. Si hay rollback, no se emite el aviso. */
 @Transactional
 public void emitir(Long usuarioId,String tipo,String titulo,String mensaje,String ruta,String clave){
  if(!TIPOS.contains(tipo)) throw new IllegalArgumentException("Tipo de aviso inválido");
  if(usuarioId==null || clave==null || clave.isBlank() || clave.length()>170 ||
    titulo==null || titulo.length()>140 || mensaje==null || mensaje.length()>750 ||
    ruta==null || ruta.length()>220 || !ruta.startsWith("/sistema/"))
   throw new IllegalArgumentException("Aviso inválido");
  Usuario u=usuarios.findById(usuarioId).orElse(null);
  if(u==null || !u.isActivo())return;
  if(avisos.existsByUsuario_IdAndClaveEvento(usuarioId,clave))return;
  Notificacion n=new Notificacion();n.setUsuario(u);n.setTipo(tipo);
  n.setTitulo(titulo);n.setMensaje(mensaje);n.setRuta(ruta);n.setClaveEvento(clave);
  NotificacionPreferencia p=preferencias.findById(usuarioId).orElseGet(NotificacionPreferencia::new);
  boolean comprobante="PAGOS".equals(tipo) && clave.startsWith("comprobante-pago:");
  if((!comprobante && (!p.isCorreoActivo() || !p.permite(tipo))) || !u.isCorreoVerificado() || u.getCorreo()==null || u.getCorreo().isBlank()){
   n.setEmailEstado("OMITIDO");n.setEmailProximoIntento(null);
  }
  avisos.save(n);
 }
 @Transactional(readOnly=true)
 public Page<NotificacionResponse> listar(Long usuarioId,int pagina,int tamano,String tipo,boolean noLeidas){
  if(pagina<0 || tamano<1 || tamano>50)throw new ApiException(HttpStatus.BAD_REQUEST,"Paginación inválida");
  if(tipo!=null && !tipo.isBlank() && !TIPOS.contains(tipo))throw new ApiException(HttpStatus.BAD_REQUEST,"Filtro inválido");
  Pageable pg=PageRequest.of(pagina,tamano,Sort.by(Sort.Direction.DESC,"creadoEn","id"));
  boolean filtrarTipo=tipo!=null && !tipo.isBlank();
  Page<Notificacion> lista=noLeidas && filtrarTipo
    ? avisos.findByUsuario_IdAndTipoAndLeidaEnIsNullAndOcultaEnIsNull(usuarioId,tipo,pg)
    :noLeidas ? avisos.findByUsuario_IdAndLeidaEnIsNullAndOcultaEnIsNull(usuarioId,pg)
    :filtrarTipo ? avisos.findByUsuario_IdAndTipoAndOcultaEnIsNull(usuarioId,tipo,pg)
    :avisos.findByUsuario_IdAndOcultaEnIsNull(usuarioId,pg);
  return lista.map(NotificacionResponse::de);
 }
 @Transactional(readOnly=true) public long sinLeer(Long usuarioId){return avisos.countByUsuario_IdAndLeidaEnIsNullAndOcultaEnIsNull(usuarioId);}
 @Transactional
 public NotificacionResponse leer(Long usuarioId,Long id){
  Notificacion n=propia(usuarioId,id);
  if(n.getLeidaEn()==null){n.setLeidaEn(ahora());avisos.save(n);}
  return NotificacionResponse.de(n);
 }
 @Transactional public int leerTodas(Long usuarioId){return avisos.marcarTodas(usuarioId,ahora());}
 @Transactional public void ocultar(Long usuarioId,Long id){
  Notificacion n=propia(usuarioId,id);n.setOcultaEn(ahora());
  if(java.util.Set.of("PENDIENTE","REINTENTO").contains(n.getEmailEstado())){
   n.setEmailEstado("OMITIDO");n.setEmailProximoIntento(null);
  }
  avisos.save(n);
 }
 private Notificacion propia(Long usuarioId,Long id){
  return avisos.findByIdAndUsuario_IdAndOcultaEnIsNull(id,usuarioId)
   .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Notificación no encontrada"));
 }
 @Transactional(readOnly=true)
 public NotificacionPreferenciasRequest preferencias(Long id){
  NotificacionPreferencia p=preferencias.findById(id).orElseGet(NotificacionPreferencia::new);
  return new NotificacionPreferenciasRequest(p.isCorreoActivo(),p.isRutinas(),p.isAlimentacion(),p.isPagos(),p.isMembresias(),p.isEntrenadores(),p.isCitas());
 }
 @Transactional
 public NotificacionPreferenciasRequest guardarPreferencias(Long id,NotificacionPreferenciasRequest d){
  NotificacionPreferencia p=preferencias.findById(id).orElseGet(NotificacionPreferencia::new);
  p.setUsuarioId(id);p.setCorreoActivo(d.correoActivo());p.setRutinas(d.rutinas());
  p.setAlimentacion(d.alimentacion());p.setPagos(d.pagos());p.setMembresias(d.membresias());p.setEntrenadores(d.entrenadores());p.setCitas(d.citas());
  preferencias.save(p);return preferencias(id);
 }
}
