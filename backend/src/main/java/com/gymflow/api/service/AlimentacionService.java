package com.gymflow.api.service;
import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.repository.*;
import java.util.List;
import java.util.Set;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AlimentacionService {
 private final UsuarioRepository usuarios;private final EntrenadorClienteRepository relaciones;
 private final PlanAlimentarioRepository planes;private final BeneficiosService beneficios;
 private NotificacionService notificaciones;
 @org.springframework.beans.factory.annotation.Autowired
 public void notificaciones(NotificacionService n){this.notificaciones=n;}

 public AlimentacionService(UsuarioRepository usuarios,EntrenadorClienteRepository relaciones,
  PlanAlimentarioRepository planes,BeneficiosService beneficios){this.usuarios=usuarios;
  this.relaciones=relaciones;this.planes=planes;this.beneficios=beneficios;}
 private Usuario autorizado(Long coach,Long cliente){
  if(!relaciones.existsByEntrenador_IdAndCliente_IdAndActivoTrue(coach,cliente))
   throw new ApiException(HttpStatus.FORBIDDEN,"El alumno no está vinculado contigo");
  beneficios.requierePremium(cliente);
  return usuarios.findById(cliente).filter(Usuario::isActivo).orElseThrow(()->
   new ApiException(HttpStatus.NOT_FOUND,"Alumno no encontrado"));
 }
 @Transactional(readOnly=true)
 public List<PlanAlimentarioResponse> verEntrenador(Long coach,Long cliente){
  autorizado(coach,cliente);
  return planes.findTop15ByCliente_IdAndOcultoFalseOrderByCreadoEnDesc(cliente).stream().map(PlanAlimentarioResponse::de).toList();
 }
 @Transactional(readOnly=true)
 public List<PlanAlimentarioResponse> verCliente(Long id){
  beneficios.requierePremium(id);
  return planes.findTop15ByCliente_IdAndOcultoFalseOrderByCreadoEnDesc(id).stream().map(PlanAlimentarioResponse::de).toList();
 }

 private PlanAlimentario planPropio(Long coachId,Long clienteId,Long planId){
  if(!relaciones.existsByEntrenador_IdAndCliente_IdAndActivoTrue(coachId,clienteId))
   throw new ApiException(HttpStatus.FORBIDDEN,"Este alumno no está vinculado contigo");
  return planes.findById(planId)
   .filter(p->p.getCliente().getId().equals(clienteId) && p.getEntrenador().getId().equals(coachId) && !p.isOculto())
   .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Plan alimenticio no encontrado"));
 }
 private static void comprobarComidas(PlanAlimentarioRequest req){
  if(req.comidas()==null || req.comidas().isEmpty() || req.comidas().size()>36)
   throw new ApiException(HttpStatus.BAD_REQUEST,"Agrega entre 1 y 36 comidas");
  if(req.comidas().stream().anyMatch(x->x.dia()<1||x.dia()>7||!Set.of("DESAYUNO","ALMUERZO","CENA","REFRIGERIO").contains(x.momento())
   ||x.descripcion()==null||x.descripcion().isBlank()))
   throw new ApiException(HttpStatus.BAD_REQUEST,"Revisa los días, tipos y descripciones de las comidas");
 }
 @Transactional
 public PlanAlimentarioResponse actualizar(Long coachId,Long clienteId,Long planId,PlanAlimentarioRequest req){
  PlanAlimentario p=planPropio(coachId,clienteId,planId);
  if(!p.isActivo()) throw new ApiException(HttpStatus.CONFLICT,"Los planes archivados no se pueden editar");
  beneficios.requierePremium(clienteId);
  comprobarComidas(req);
  p.setTitulo(req.titulo().strip());p.setObjetivo(req.objetivo().strip());p.setIndicaciones(req.indicaciones());
  p.getComidas().clear();
  for(var comida:req.comidas()){
   ComidaPlan c=new ComidaPlan();c.setPlan(p);c.setDia(comida.dia());c.setMomento(comida.momento());
   c.setDescripcion(comida.descripcion().strip());p.getComidas().add(c);
  }
  p.setActualizadoEn(OffsetDateTime.now(ZoneOffset.UTC));
  var actualizado=planes.saveAndFlush(p);
  if(notificaciones!=null)notificaciones.emitir(clienteId,"ALIMENTACION","Tu plan alimenticio fue actualizado",
    "Tu entrenador actualizó el plan: "+actualizado.getTitulo()+". Revisa el menú y las indicaciones.","/sistema/alimentacion?plan="+actualizado.getId(),
    "alimentacion-edicion:"+actualizado.getId()+":"+actualizado.getActualizadoEn());
  return PlanAlimentarioResponse.de(actualizado);
 }
 @Transactional
 public void eliminar(Long coachId,Long clienteId,Long planId){
  PlanAlimentario p=planPropio(coachId,clienteId,planId);
  // Ocultar, sin borrar el historial de publicación ni las asociaciones del cliente.
  p.setActivo(false);p.setOculto(true);p.setActualizadoEn(OffsetDateTime.now(ZoneOffset.UTC));
  planes.saveAndFlush(p);
 }

 @Transactional
 public PlanAlimentarioResponse publicar(Long coachId,Long clienteId,PlanAlimentarioRequest req){
  // Bloqueo transaccional para reemplazar plan activo sin carreras de publicación.
  Usuario alumno=usuarios.bloquearPorId(clienteId).filter(Usuario::isActivo).orElseThrow(()->
    new ApiException(HttpStatus.NOT_FOUND,"Alumno no encontrado"));
  autorizado(coachId,clienteId);
  Usuario coach=usuarios.findById(coachId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Entrenador no encontrado"));
  comprobarComidas(req);
  planes.findFirstByCliente_IdAndActivoTrue(clienteId).ifPresent(x->{x.setActivo(false);planes.saveAndFlush(x);});
  PlanAlimentario p=new PlanAlimentario();p.setCliente(alumno);p.setEntrenador(coach);
  p.setTitulo(req.titulo().strip());p.setObjetivo(req.objetivo().strip());p.setIndicaciones(req.indicaciones());
  for(var comida:req.comidas()){
    ComidaPlan c=new ComidaPlan();c.setPlan(p);c.setDia(comida.dia());c.setMomento(comida.momento());
    c.setDescripcion(comida.descripcion().strip());p.getComidas().add(c);
  }
  var publicado=planes.saveAndFlush(p);
  if(notificaciones!=null)notificaciones.emitir(clienteId,"ALIMENTACION","Tienes un plan alimenticio nuevo",
    "Ya está disponible el plan: "+publicado.getTitulo()+". Consulta tus comidas por día.","/sistema/alimentacion?plan="+publicado.getId(),
    "alimentacion-publicada:"+publicado.getId());
  return PlanAlimentarioResponse.de(publicado);
 }
}
