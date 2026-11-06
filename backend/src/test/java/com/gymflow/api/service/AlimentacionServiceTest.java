package com.gymflow.api.service;
import com.gymflow.api.dto.PlanAlimentarioRequest;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.Usuario;
import com.gymflow.api.model.enums.EstadoUsuario;
import com.gymflow.api.repository.*;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AlimentacionServiceTest {
 private Usuario usuario(long id){
  try{var u=new Usuario();Field f=Usuario.class.getDeclaredField("id");f.setAccessible(true);f.set(u,id);u.setEstado(EstadoUsuario.ACTIVO);return u;}
  catch(Exception e){throw new RuntimeException(e);}
 }
 @Test void entrenadorAjenoNoPuedeConsultarNiPublicar(){
  UsuarioRepository users=mock(UsuarioRepository.class);EntrenadorClienteRepository links=mock(EntrenadorClienteRepository.class);
  PlanAlimentarioRepository plans=mock(PlanAlimentarioRepository.class);BeneficiosService benefits=mock(BeneficiosService.class);
  AlimentacionService s=new AlimentacionService(users,links,plans,benefits);
  when(links.existsByEntrenador_IdAndCliente_IdAndActivoTrue(4L,9L)).thenReturn(false);
  when(users.bloquearPorId(9L)).thenReturn(Optional.of(usuario(9L)));
  ApiException ex=assertThrows(ApiException.class,()->s.verEntrenador(4L,9L));
  assertEquals(HttpStatus.FORBIDDEN,ex.getStatus());
  assertThrows(ApiException.class,()->s.publicar(4L,9L,
   new PlanAlimentarioRequest("Semana A","Hábitos generales","",List.of(new PlanAlimentarioRequest.Comida(1,"DESAYUNO","Fruta")))));
  verifyNoInteractions(plans);
 }
 @Test void premiumEsObligatorio(){
  UsuarioRepository users=mock(UsuarioRepository.class);EntrenadorClienteRepository links=mock(EntrenadorClienteRepository.class);
  PlanAlimentarioRepository plans=mock(PlanAlimentarioRepository.class);BeneficiosService benefits=mock(BeneficiosService.class);
  AlimentacionService s=new AlimentacionService(users,links,plans,benefits);
  when(links.existsByEntrenador_IdAndCliente_IdAndActivoTrue(4L,9L)).thenReturn(true);
  doThrow(new ApiException(HttpStatus.FORBIDDEN,"Premium requerido")).when(benefits).requierePremium(9L);
  assertThrows(ApiException.class,()->s.verEntrenador(4L,9L));
  verifyNoInteractions(plans);
 }
}
