package com.gymflow.api.service;
import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class DeporteEdicionTest {
 private static void id(Object instance,String name,long value){
  try{var f=instance.getClass().getDeclaredField(name);f.setAccessible(true);f.set(instance,value);}
  catch(Exception ex){throw new RuntimeException(ex);}
 }
 @Test void entrenadorNoPuedeEditarRutinaDeOtro(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var exercise=mock(EjercicioRepository.class);var routines=mock(RutinaRepository.class);
  var assignments=mock(AsignacionRutinaRepository.class);var benefits=mock(BeneficiosService.class);
  var service=new DeporteService(users,links,exercise,routines,assignments,benefits);
  var request=new RutinaRequest("Nueva", "", List.of(new RutinaEjercicioRequest(1L,1,3,12,60,BigDecimal.ZERO,null)));
  ApiException e=assertThrows(ApiException.class,()->service.actualizarRutina(8L,5L,request));
  assertEquals(HttpStatus.NOT_FOUND,e.getStatus());verify(routines).findByIdAndEntrenador_Id(8L,5L);
 }
 @Test void rutinaAsignadaNoPermiteCambiarEjercicios(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var exercise=mock(EjercicioRepository.class);var routines=mock(RutinaRepository.class);
  var assignments=mock(AsignacionRutinaRepository.class);var benefits=mock(BeneficiosService.class);
  var service=new DeporteService(users,links,exercise,routines,assignments,benefits);
  Rutina rutina=new Rutina();id(rutina,"id",8L);
  Ejercicio ej=new Ejercicio();id(ej,"id",1L);
  RutinaEjercicio re=new RutinaEjercicio();re.setRutina(rutina);re.setEjercicio(ej);re.setOrden(1);
  re.setSeriesObjetivo(3);re.setRepsObjetivo(12);re.setDescansoSeg(60);
  rutina.getEjercicios().add(re);
  when(routines.findByIdAndEntrenador_Id(8L,5L)).thenReturn(Optional.of(rutina));
  when(assignments.existsByRutina_Id(8L)).thenReturn(true);
  var request=new RutinaRequest("Nuevo nombre", "",List.of(new RutinaEjercicioRequest(1L,1,4,12,60,BigDecimal.ZERO,null)));
  ApiException e=assertThrows(ApiException.class,()->service.actualizarRutina(8L,5L,request));
  assertEquals(HttpStatus.CONFLICT,e.getStatus());verify(routines,never()).saveAndFlush(any());
 }
 @Test void clienteSoloConsultaListadoDeRutinasDisponibles(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var exercise=mock(EjercicioRepository.class);var routines=mock(RutinaRepository.class);
  var assignments=mock(AsignacionRutinaRepository.class);var benefits=mock(BeneficiosService.class);
  var service=new DeporteService(users,links,exercise,routines,assignments,benefits);
  when(assignments.listarDisponiblesCliente(eq(42L),any(org.springframework.data.domain.Pageable.class)))
      .thenReturn(org.springframework.data.domain.Page.empty());
  var result=service.misRutinas(42L,0,10);
  assertTrue(result.isEmpty());
  verify(benefits).requiereEntrenador(42L);
  verify(assignments).listarDisponiblesCliente(eq(42L),any(org.springframework.data.domain.Pageable.class));
  verifyNoMoreInteractions(assignments);
 }
 @Test void rutinaAsignadaSeArchivaSinEliminarHistorial(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var exercise=mock(EjercicioRepository.class);var routines=mock(RutinaRepository.class);
  var assignments=mock(AsignacionRutinaRepository.class);var benefits=mock(BeneficiosService.class);
  var service=new DeporteService(users,links,exercise,routines,assignments,benefits);
  Rutina rutina=new Rutina();id(rutina,"id",8L);
  when(routines.findByIdAndEntrenador_Id(8L,5L)).thenReturn(Optional.of(rutina));
  when(assignments.existsByRutina_Id(8L)).thenReturn(true);
  service.eliminarRutina(8L,5L);
  assertFalse(rutina.isActiva());verify(routines).saveAndFlush(rutina);verify(routines,never()).delete(any());
 }
 @Test void rutinaSinAsignacionesTambienSeArchiva(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var exercise=mock(EjercicioRepository.class);var routines=mock(RutinaRepository.class);
  var assignments=mock(AsignacionRutinaRepository.class);var benefits=mock(BeneficiosService.class);
  var service=new DeporteService(users,links,exercise,routines,assignments,benefits);
  Rutina rutina=new Rutina();id(rutina,"id",9L);
  when(routines.findByIdAndEntrenador_Id(9L,5L)).thenReturn(Optional.of(rutina));
  service.eliminarRutina(9L,5L);
  assertFalse(rutina.isActiva());
  verify(routines).saveAndFlush(rutina);
  verify(routines,never()).delete(any());
  verifyNoInteractions(assignments);
 }
 @Test void listarRutinasIncluyeArchivadas(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var exercise=mock(EjercicioRepository.class);var routines=mock(RutinaRepository.class);
  var assignments=mock(AsignacionRutinaRepository.class);var benefits=mock(BeneficiosService.class);
  var service=new DeporteService(users,links,exercise,routines,assignments,benefits);
  when(routines.findByEntrenador_Id(eq(5L),any(org.springframework.data.domain.Pageable.class)))
      .thenReturn(org.springframework.data.domain.Page.empty());
  assertTrue(service.listarRutinas(5L,0,10).isEmpty());
  verify(routines).findByEntrenador_Id(eq(5L),any(org.springframework.data.domain.Pageable.class));
  verify(routines,never()).findByEntrenador_IdAndActivaTrue(eq(5L),any(org.springframework.data.domain.Pageable.class));
 }
 @Test void reactivarRutinaArchivada(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var exercise=mock(EjercicioRepository.class);var routines=mock(RutinaRepository.class);
  var assignments=mock(AsignacionRutinaRepository.class);var benefits=mock(BeneficiosService.class);
  var service=new DeporteService(users,links,exercise,routines,assignments,benefits);
  Rutina rutina=new Rutina();id(rutina,"id",8L);rutina.setActiva(false);
  Usuario entrenador=new Usuario();id(entrenador,"id",5L);rutina.setEntrenador(entrenador);
  when(routines.findByIdAndEntrenador_Id(8L,5L)).thenReturn(Optional.of(rutina));
  when(routines.saveAndFlush(rutina)).thenReturn(rutina);
  var result=service.reactivarRutina(8L,5L);
  assertTrue(result.activa());verify(routines).saveAndFlush(rutina);verify(routines,never()).delete(any());
 }
}
