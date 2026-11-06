package com.gymflow.api.service;

import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.AsignacionRutina;
import com.gymflow.api.model.Rutina;
import com.gymflow.api.model.Usuario;
import com.gymflow.api.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeporteDesasignacionTest {
    private final UsuarioRepository usuarios=mock(UsuarioRepository.class);
    private final EntrenadorClienteRepository relaciones=mock(EntrenadorClienteRepository.class);
    private final EjercicioRepository ejercicios=mock(EjercicioRepository.class);
    private final RutinaRepository rutinas=mock(RutinaRepository.class);
    private final AsignacionRutinaRepository asignaciones=mock(AsignacionRutinaRepository.class);
    private final BeneficiosService beneficios=mock(BeneficiosService.class);
    private final DeporteService deporte=new DeporteService(usuarios,relaciones,ejercicios,rutinas,asignaciones,beneficios);

    private static void id(Object objeto,long id){
        try {
            var campo=objeto.getClass().getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(objeto,id);
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
    }
    private AsignacionRutina asignacion() {
        Usuario alumno=new Usuario();id(alumno,42L);
        Usuario entrenador=new Usuario();id(entrenador,5L);
        Rutina rutina=new Rutina();id(rutina,8L);rutina.setNombre("Fuerza");rutina.setEntrenador(entrenador);
        AsignacionRutina a=new AsignacionRutina();id(a,99L);
        a.setRutina(rutina);a.setCliente(alumno);a.setEntrenador(entrenador);
        return a;
    }
    private void autorizado(AsignacionRutina a){
        when(asignaciones.clienteIdAsignacion(8L,99L,5L)).thenReturn(Optional.of(42L));
        when(usuarios.bloquearPorId(42L)).thenReturn(Optional.of(a.getCliente()));
        when(asignaciones.findById(99L)).thenReturn(Optional.of(a));
        when(asignaciones.saveAndFlush(a)).thenReturn(a);
    }

    @Test void retiraSoloUnaAsignacionSinEliminarRutinaNiSesiones(){
        AsignacionRutina a=asignacion();autorizado(a);
        var result=deporte.cancelarAsignacion(8L,99L,5L);
        assertEquals("CANCELADA",result.estado());
        assertNotNull(a.getTerminaEn());
        assertEquals(8L,result.rutina().id().longValue());
        verify(asignaciones).saveAndFlush(a);
        verify(asignaciones,never()).delete(any());
        verifyNoInteractions(rutinas);
    }

    @Test void rechazaRutinaAjenaSinRevelarElAlumno(){
        ApiException err=assertThrows(ApiException.class,()->deporte.cancelarAsignacion(8L,99L,17L));
        assertEquals(HttpStatus.NOT_FOUND,err.getStatus());
        verify(usuarios,never()).bloquearPorId(any());
        verify(asignaciones,never()).saveAndFlush(any());
    }

    @Test void noPermiteCancelarDosVeces(){
        AsignacionRutina a=asignacion();a.setEstado("CANCELADA");autorizado(a);
        ApiException err=assertThrows(ApiException.class,()->deporte.cancelarAsignacion(8L,99L,5L));
        assertEquals(HttpStatus.CONFLICT,err.getStatus());
        verify(asignaciones,never()).saveAndFlush(any());
    }

    @Test void noRetiraUnaRutinaConEntrenamientoEnCurso(){
        AsignacionRutina a=asignacion();autorizado(a);
        when(asignaciones.tieneSesionEnCurso(99L)).thenReturn(true);
        ApiException err=assertThrows(ApiException.class,()->deporte.cancelarAsignacion(8L,99L,5L));
        assertEquals(HttpStatus.CONFLICT,err.getStatus());
        assertEquals("ACTIVA",a.getEstado());
        verify(asignaciones,never()).saveAndFlush(any());
    }
}
