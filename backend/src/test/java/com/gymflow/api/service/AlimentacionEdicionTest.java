package com.gymflow.api.service;
import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.lang.reflect.Field;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AlimentacionEdicionTest {
 private static void id(Usuario u,long id){try{Field f=Usuario.class.getDeclaredField("id");f.setAccessible(true);f.set(u,id);}catch(Exception ex){throw new RuntimeException(ex);}}
 private static void id(PlanAlimentario p,long id){try{Field f=PlanAlimentario.class.getDeclaredField("id");f.setAccessible(true);f.set(p,id);}catch(Exception ex){throw new RuntimeException(ex);}}
 private static PlanAlimentarioRequest request(){return new PlanAlimentarioRequest("Plan revisado","Comer mejor","Beber agua",List.of(new PlanAlimentarioRequest.Comida(1,"DESAYUNO","Avena")));}
 @Test void noEditaPlanAjeno(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var plans=mock(PlanAlimentarioRepository.class);var benefits=mock(BeneficiosService.class);
  var service=new AlimentacionService(users,links,plans,benefits);
  ApiException ex=assertThrows(ApiException.class,()->service.actualizar(3L,4L,7L,request()));
  assertEquals(HttpStatus.FORBIDDEN,ex.getStatus());verifyNoInteractions(plans);
 }
 @Test void editarConservaIdentidadYReemplazaComidas(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var plans=mock(PlanAlimentarioRepository.class);var benefits=mock(BeneficiosService.class);
  Usuario coach=new Usuario();id(coach,3L);coach.setNombre("Ana");coach.setApellido("Ruiz");
  Usuario client=new Usuario();id(client,4L);
  PlanAlimentario plan=new PlanAlimentario();id(plan,7L);plan.setEntrenador(coach);plan.setCliente(client);
  ComidaPlan old=new ComidaPlan();old.setPlan(plan);old.setDia(1);old.setMomento("ALMUERZO");old.setDescripcion("Antigua");plan.getComidas().add(old);
  when(links.existsByEntrenador_IdAndCliente_IdAndActivoTrue(3L,4L)).thenReturn(true);
  when(plans.findById(7L)).thenReturn(Optional.of(plan));
  when(plans.saveAndFlush(plan)).thenReturn(plan);
  var service=new AlimentacionService(users,links,plans,benefits);
  var output=service.actualizar(3L,4L,7L,request());
  assertEquals(7L,output.id());assertEquals(1,plan.getComidas().size());
  assertEquals("Avena",plan.getComidas().get(0).getDescripcion());
 }
 @Test void eliminarOcultaEnLugarDeBorrar(){
  var users=mock(UsuarioRepository.class);var links=mock(EntrenadorClienteRepository.class);
  var plans=mock(PlanAlimentarioRepository.class);var benefits=mock(BeneficiosService.class);
  Usuario coach=new Usuario();id(coach,3L);Usuario client=new Usuario();id(client,4L);
  PlanAlimentario p=new PlanAlimentario();id(p,7L);p.setEntrenador(coach);p.setCliente(client);
  when(links.existsByEntrenador_IdAndCliente_IdAndActivoTrue(3L,4L)).thenReturn(true);
  when(plans.findById(7L)).thenReturn(Optional.of(p));
  new AlimentacionService(users,links,plans,benefits).eliminar(3L,4L,7L);
  assertTrue(p.isOculto());assertFalse(p.isActivo());verify(plans).saveAndFlush(p);verify(plans,never()).delete(any());
 }
}
