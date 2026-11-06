package com.gymflow.api.service;
import com.gymflow.api.dto.*;
import com.gymflow.api.model.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.repository.*;
import java.time.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AtencionPremiumService {
 private final UsuarioRepository usuarios;
 private final EntrenadorClienteRepository relaciones;
 private final AtencionPremiumRepository atenciones;
 private final BeneficiosService beneficios;
 private NotificacionService notificaciones;
 @org.springframework.beans.factory.annotation.Autowired
 public void notificaciones(NotificacionService n){this.notificaciones=n;}
 public AtencionPremiumService(UsuarioRepository usuarios,EntrenadorClienteRepository relaciones,
  AtencionPremiumRepository atenciones,BeneficiosService beneficios){
  this.usuarios=usuarios;this.relaciones=relaciones;this.atenciones=atenciones;this.beneficios=beneficios;
 }
 @Transactional(readOnly=true)
 public com.gymflow.api.model.enums.NivelMembresia nivelAsignado(Long entrenadorId,Long clienteId){
  if(!relaciones.existsByEntrenador_IdAndCliente_IdAndActivoTrue(entrenadorId,clienteId))
   throw new ApiException(HttpStatus.FORBIDDEN,"Cliente no asignado");
  return beneficios.nivelVigente(clienteId);
 }
 private Usuario validar(Long entrenadorId,Long clienteId){
  // Bloqueo común del cliente: serializa reservaciones del mismo miembro.
  Usuario cliente=usuarios.bloquearPorId(clienteId).filter(Usuario::isActivo)
   .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cliente no encontrado"));
  if(!relaciones.existsByEntrenador_IdAndCliente_IdAndActivoTrue(entrenadorId,clienteId))
   throw new ApiException(HttpStatus.FORBIDDEN,"No eres entrenador de este cliente");
  beneficios.requierePremium(clienteId);
  return cliente;
 }
 @Transactional
 public AtencionPremiumResponse crear(Long entrenadorId,Long clienteId,String tipo,AtencionPremiumRequest req){
  Usuario cliente=validar(entrenadorId,clienteId);
  Usuario entrenador=usuarios.findById(entrenadorId).orElseThrow();
  String notas=req.notas()==null?"":req.notas().strip();
  if("EVALUACION".equals(tipo) && notas.length()<10)
   throw new ApiException(HttpStatus.BAD_REQUEST,"La evaluación necesita observaciones de al menos 10 caracteres");
  OffsetDateTime fecha;
  String estado;
  if("SESION_PERSONAL".equals(tipo)){
   if(req.fecha()==null || !req.fecha().isAfter(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10)))
    throw new ApiException(HttpStatus.BAD_REQUEST,"Programa la sesión para una fecha futura");
   if(req.fecha().isAfter(OffsetDateTime.now(ZoneOffset.UTC).plusMonths(12)))
    throw new ApiException(HttpStatus.BAD_REQUEST,"No puedes reservar con más de 12 meses de antelación");
   // Serializar la agenda del entrenador también entre distintos clientes.
   usuarios.bloquearPorId(entrenadorId).orElseThrow();
   fecha=req.fecha(); estado="PROGRAMADA";
   if(fecha.isAfter(beneficios.vencimiento(clienteId)))
    throw new ApiException(HttpStatus.CONFLICT,"La membresía debe estar vigente el día de la sesión");
   ZoneId zona=ZoneId.of("America/Guayaquil");
   LocalDate mes=fecha.atZoneSameInstant(zona).toLocalDate().withDayOfMonth(1);
   OffsetDateTime desde=mes.atStartOfDay(zona).toOffsetDateTime();
   OffsetDateTime hasta=mes.plusMonths(1).atStartOfDay(zona).toOffsetDateTime();
   if(atenciones.countByCliente_IdAndTipoAndEstadoNotAndFechaGreaterThanEqualAndFechaLessThan(
    clienteId,"SESION_PERSONAL","CANCELADA",desde,hasta)>=2)
    throw new ApiException(HttpStatus.CONFLICT,"Premium permite hasta 2 sesiones personales programadas por mes");
   if(atenciones.existsByEntrenador_IdAndTipoAndEstadoAndFechaBetween(entrenadorId,"SESION_PERSONAL","PROGRAMADA",
     fecha.minusMinutes(59),fecha.plusMinutes(59)))
    throw new ApiException(HttpStatus.CONFLICT,"El entrenador ya tiene una sesión cercana a esa hora");
  } else if("EVALUACION".equals(tipo)) { fecha=OffsetDateTime.now(ZoneOffset.UTC); estado="COMPLETADA"; }
  else throw new ApiException(HttpStatus.BAD_REQUEST,"Tipo de atención inválido");
  AtencionPremium a=new AtencionPremium();a.setCliente(cliente);a.setEntrenador(entrenador);
  a.setTipo(tipo);a.setEstado(estado);a.setFecha(fecha);a.setNotas(notas);
  var guardada=atenciones.saveAndFlush(a);
  if(notificaciones!=null){
   if("SESION_PERSONAL".equals(tipo)){
    notificaciones.emitir(clienteId,"CITAS","Sesión personal programada",
      "Tu entrenador ha programado una sesión personal para ti.",
      "/sistema/premium?cita="+guardada.getId(),"cita-creada-cliente:"+guardada.getId());
    notificaciones.emitir(entrenadorId,"CITAS","Sesión personal programada",
      "Se ha programado una sesión para "+a.getCliente().getNombre()+" "+a.getCliente().getApellido()+".",
      "/sistema/alumnos?cliente="+clienteId,"cita-creada-coach:"+guardada.getId());
   }else{
    notificaciones.emitir(clienteId,"CITAS","Nueva evaluación disponible",
      "Tu entrenador registró una evaluación de tu progreso.",
      "/sistema/premium?cita="+guardada.getId(),"evaluacion-creada:"+guardada.getId());
   }
  }
  return AtencionPremiumResponse.de(guardada);
 }
 @Transactional(readOnly=true)
 public List<AtencionPremiumResponse> delCliente(Long clienteId){return atenciones.findTop50ByCliente_IdOrderByFechaDesc(clienteId)
  .stream().map(AtencionPremiumResponse::de).toList();}
 @Transactional(readOnly=true)
 public List<AtencionPremiumResponse> delEntrenador(Long entrenadorId,Long clienteId){
  if(!relaciones.existsByEntrenador_IdAndCliente_IdAndActivoTrue(entrenadorId,clienteId))
   throw new ApiException(HttpStatus.FORBIDDEN,"Cliente no asignado");
  return atenciones.findTop50ByEntrenador_IdAndCliente_IdOrderByFechaDesc(entrenadorId,clienteId)
   .stream().map(AtencionPremiumResponse::de).toList();
 }
 @Transactional
 public AtencionPremiumResponse completar(Long entrenadorId,Long clienteId,Long id){
  AtencionPremium a=atenciones.findById(id)
   .filter(x->x.getEntrenador().getId().equals(entrenadorId) && x.getCliente().getId().equals(clienteId))
   .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Sesión no encontrada"));
  if(!"SESION_PERSONAL".equals(a.getTipo())||!"PROGRAMADA".equals(a.getEstado()))
   throw new ApiException(HttpStatus.CONFLICT,"Esta sesión no puede completarse");
  if(a.getFecha().isAfter(OffsetDateTime.now(ZoneOffset.UTC)))
   throw new ApiException(HttpStatus.CONFLICT,"La sesión aún no ha comenzado");
  a.setEstado("COMPLETADA");var guardada=atenciones.saveAndFlush(a);
  if(notificaciones!=null)notificaciones.emitir(clienteId,"CITAS","Sesión personal completada",
    "Tu sesión personal quedó registrada como completada.","/sistema/premium?cita="+guardada.getId(),
    "cita-completada:"+guardada.getId());
  return AtencionPremiumResponse.de(guardada);
 }
 @Transactional
 public AtencionPremiumResponse cancelar(Long entrenadorId,Long clienteId,Long id){
  AtencionPremium a=atenciones.findById(id).filter(x->x.getEntrenador().getId().equals(entrenadorId)
     && x.getCliente().getId().equals(clienteId))
   .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Sesión no encontrada"));
  if(!"SESION_PERSONAL".equals(a.getTipo())||!"PROGRAMADA".equals(a.getEstado()))
   throw new ApiException(HttpStatus.CONFLICT,"Esta atención no se puede cancelar");
  a.setEstado("CANCELADA");var guardada=atenciones.saveAndFlush(a);
  if(notificaciones!=null)notificaciones.emitir(clienteId,"CITAS","Sesión personal cancelada",
    "Se canceló una sesión personal programada. Consulta con tu entrenador.","/sistema/premium?cita="+guardada.getId(),
    "cita-cancelada:"+guardada.getId());
  return AtencionPremiumResponse.de(guardada);
 }
}
