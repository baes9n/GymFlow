package com.gymflow.api.service;

import com.gymflow.api.model.Notificacion;
import com.gymflow.api.repository.NotificacionRepository;
import com.gymflow.api.repository.NotificacionPreferenciaRepository;
import com.gymflow.api.repository.MembresiaRepository;
import com.gymflow.api.repository.AtencionPremiumRepository;
import com.gymflow.api.model.Membresia;
import com.gymflow.api.model.enums.EstadoMembresia;
import java.time.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Bandeja de salida con reintentos y lease persistente. El envío nunca ocurre dentro de una compra. */
@Component
public class NotificacionEnvioProgramado {
 private static final Logger log=LoggerFactory.getLogger(NotificacionEnvioProgramado.class);
 private final NotificacionRepository avisos;
 private final NotificacionPreferenciaRepository preferencias;
 private final MembresiaRepository membresias;
 private final AtencionPremiumRepository citas;
 private final CorreoApiService correo;
 private final NotificacionService notificaciones;
 private final PagoService pagoService;
 private final ComprobantePdfService comprobantesPdf;
 @Value("${gymflow.notificaciones.activas:true}") private boolean activo;
 public NotificacionEnvioProgramado(NotificacionRepository avisos,NotificacionPreferenciaRepository preferencias,
   MembresiaRepository membresias,AtencionPremiumRepository citas,CorreoApiService correo,NotificacionService notificaciones,
   PagoService pagoService,ComprobantePdfService comprobantesPdf){
  this.avisos=avisos;this.preferencias=preferencias;this.membresias=membresias;this.citas=citas;this.correo=correo;this.notificaciones=notificaciones;this.pagoService=pagoService;this.comprobantesPdf=comprobantesPdf;
 }
 private static OffsetDateTime ahora(){return OffsetDateTime.now(ZoneOffset.UTC);}
 @Scheduled(fixedDelayString="${gymflow.notificaciones.email-cada-ms:60000}",initialDelayString="${gymflow.notificaciones.email-inicio-ms:20000}")
 public void despachar(){
  if(!activo)return;
  var ids=avisos.pendientes(ahora(),PageRequest.of(0,25)).getContent();
  for(Long id:ids){
   try{despacharUno(id);}catch(Exception ex){log.warn("No se pudo procesar notificación {} (sin datos sensibles)",id);}
  }
 }
 private void despacharUno(Long id){
  OffsetDateTime inicio=ahora();
  // UPDATE condicional y COMMIT antes de la llamada HTTP, evita envío simultáneo entre instancias.
  if(avisos.reclamar(id,inicio,inicio.plusMinutes(5))!=1)return;
  Notificacion n=avisos.findConUsuario(id).orElseThrow();
  if(n.getOcultaEn()!=null || !n.getUsuario().isActivo() || !n.getUsuario().isCorreoVerificado() ||
   (!n.getClaveEvento().startsWith("comprobante-pago:") &&
     !preferencias.findById(n.getUsuario().getId()).map(p->p.isCorreoActivo() && p.permite(n.getTipo())).orElse(true))){
   n.setEmailEstado("OMITIDO");n.setEmailProximoIntento(null);avisos.save(n);return;
  }
  try{
   if(n.getClaveEvento().startsWith("comprobante-pago:")){
    long pagoId=Long.parseLong(n.getClaveEvento().substring("comprobante-pago:".length()));
    // El comprobante se consulta SOLO para su propietario autenticado en el dominio.
    var comprobante=pagoService.comprobante(n.getUsuario().getId(),pagoId);
    byte[] pdf=comprobantesPdf.crear(comprobante);
    correo.enviarComprobante(n.getUsuario().getCorreo(),n.getTitulo(),n.getMensaje(),n.getRuta(),
      comprobante.referencia(),pdf);
   }else correo.enviarNotificacion(n.getUsuario().getCorreo(),n.getTitulo(),n.getMensaje(),n.getRuta());
   n.setEmailEstado("ENVIADO");n.setEmailEnviadoEn(ahora());n.setEmailProximoIntento(null);
  }catch(Exception ex){
   short intentos=(short)(n.getEmailIntentos()+1);n.setEmailIntentos(intentos);
   if(intentos>=5){n.setEmailEstado("FALLIDO");n.setEmailProximoIntento(null);}
   else{
    long espera= switch(intentos){case 1 -> 2;case 2 -> 10;case 3 -> 60;default -> 360;};
    n.setEmailEstado("REINTENTO");n.setEmailProximoIntento(ahora().plusMinutes(espera));
   }
   log.warn("Error temporal enviando aviso {}. Reintento {} de 5",id,intentos);
  }
  avisos.save(n);
 }
 /** Revisa recordatorios periódicamente (al iniciar y cada dos horas), con zona horaria de Ecuador. */
 @Scheduled(fixedDelayString="${gymflow.notificaciones.recordatorios-cada-ms:7200000}",initialDelayString="${gymflow.notificaciones.recordatorios-inicio-ms:45000}")
 @Transactional
 public void revisarVencimientos(){
  if(!activo)return;
  ZoneId zona=ZoneId.of("America/Guayaquil");
  LocalDate hoy=LocalDate.now(zona);
  for(int dias:new int[]{7,3,1}){
   LocalDate fecha=hoy.plusDays(dias);
   OffsetDateTime desde=fecha.atStartOfDay(zona).toOffsetDateTime();
   OffsetDateTime hasta=fecha.plusDays(1).atStartOfDay(zona).toOffsetDateTime();
   int pagina=0;
   while(true){
    var miembros=membresias.porVencer(EstadoMembresia.ACTIVA,desde,hasta,PageRequest.of(pagina,150,org.springframework.data.domain.Sort.by("id")));
    for(Membresia m:miembros){
     notificaciones.emitir(m.getCliente().getId(),"MEMBRESIAS","Tu membresía está por vencer",
      "Tu membresía vence el "+fecha+" (en "+dias+(dias==1?" día).":" días).")+" Revisa tu vigencia.",
      "/sistema/planes","membresia-vencimiento:"+m.getId()+":"+fecha+":"+dias);
    }
    if(!miembros.hasNext())break;
    pagina++;
   }
  }
 }
 @Scheduled(fixedDelayString="${gymflow.notificaciones.citas-cada-ms:7200000}",initialDelayString="${gymflow.notificaciones.citas-inicio-ms:55000}")
 @Transactional
 public void avisarCitasProximas(){
  if(!activo)return;
  OffsetDateTime desde=ahora(),hasta=desde.plusHours(24);
  int pagina=0;
  while(true){
   var eventos=citas.findByTipoAndEstadoAndFechaGreaterThanAndFechaLessThanEqual(
     "SESION_PERSONAL","PROGRAMADA",desde,hasta,PageRequest.of(pagina,120,org.springframework.data.domain.Sort.by("id")));
   for(var cita:eventos){
    notificaciones.emitir(cita.getCliente().getId(),"CITAS","Tu sesión se acerca",
      "Tu sesión personal está programada para el "+cita.getFecha()+". Revisa su detalle.",
      "/sistema/premium?cita="+cita.getId(),"cita-recordatorio-cliente:"+cita.getId());
    notificaciones.emitir(cita.getEntrenador().getId(),"CITAS","Sesión próxima con un alumno",
      "Tienes una sesión con "+cita.getCliente().getNombre()+" "+cita.getCliente().getApellido()+" el "+cita.getFecha()+".",
      "/sistema/alumnos?cliente="+cita.getCliente().getId(),"cita-recordatorio-coach:"+cita.getId());
   }
   if(!eventos.hasNext())break;
   pagina++;
  }
 }
}
