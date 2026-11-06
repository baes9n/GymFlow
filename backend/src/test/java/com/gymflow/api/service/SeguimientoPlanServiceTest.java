package com.gymflow.api.service;

import com.gymflow.api.dto.FinalizarPlanRequest;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.repository.*;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeguimientoPlanServiceTest {
    @Mock UsuarioRepository usuarios;
    @Mock MembresiaRepository membresias;
    @Mock AsignacionRutinaRepository asignaciones;
    @Mock EntrenadorClienteRepository relaciones;
    @Mock RutinaEjercicioRepository detalles;
    @Mock SesionRepository sesiones;
    @Mock SerieRealizadaRepository series;
    @Mock MedidaCorporalRepository medidas;
    @Mock SesionExcepcionRepository excepciones;
    @Mock AsistenciaRepository asistencias;
    @InjectMocks SeguimientoService service;
    Usuario usuario;
    Sesion sesion;
    RutinaEjercicio ejercicioA;
    RutinaEjercicio ejercicioB;

    private static void id(Object objeto,long value) {
        try { Field f=objeto.getClass().getDeclaredField("id");f.setAccessible(true);f.set(objeto,value); }
        catch(Exception e){throw new AssertionError(e);}
    }
    @BeforeEach void setup(){
        usuario=new Usuario();id(usuario,8);
        Rutina rutina=new Rutina();id(rutina,12);
        AsignacionRutina asignacion=new AsignacionRutina();id(asignacion,15);asignacion.setRutina(rutina);
        sesion=new Sesion();id(sesion,19);sesion.setCliente(usuario);sesion.setAsignacion(asignacion);
        ejercicioA=new RutinaEjercicio();id(ejercicioA,21);ejercicioA.setRutina(rutina);
        ejercicioA.setSeriesObjetivo(3);ejercicioA.setRepsObjetivo(12);ejercicioA.setCargaObjetivoKg(new BigDecimal("20.00"));
        Ejercicio catalogoA=new Ejercicio();id(catalogoA,22);catalogoA.setNombre("Press de banca");ejercicioA.setEjercicio(catalogoA);
        ejercicioB=new RutinaEjercicio();id(ejercicioB,23);ejercicioB.setRutina(rutina);
        ejercicioB.setSeriesObjetivo(2);ejercicioB.setRepsObjetivo(8);ejercicioB.setCargaObjetivoKg(new BigDecimal("10.00"));
        Ejercicio catalogoB=new Ejercicio();id(catalogoB,24);catalogoB.setNombre("Sentadilla");ejercicioB.setEjercicio(catalogoB);
        lenient().when(usuarios.bloquearPorId(8L)).thenReturn(Optional.of(usuario));
        lenient().when(sesiones.findByIdAndCliente_Id(19L,8L)).thenReturn(Optional.of(sesion));
        lenient().when(detalles.findByRutina_IdOrderByOrdenAsc(12L)).thenReturn(List.of(ejercicioA,ejercicioB));
        lenient().when(series.saveAllAndFlush(anyList())).thenAnswer(inv->inv.getArgument(0));
        lenient().when(sesiones.saveAndFlush(any(Sesion.class))).thenAnswer(inv->inv.getArgument(0));
    }
    @Test void confirmaPlanEnUnaOperacion(){
        var result=service.finalizarSegunPlan(8L,19L,new FinalizarPlanRequest(true,List.of()));
        assertEquals("COMPLETADA",result.estado());
        assertEquals("PLAN_CONFIRMADO",result.modoRegistro());
        assertEquals(5,result.series().size());
        verify(series).saveAllAndFlush(anyList());
    }
    @Test void ejerciciosOmitidosNoSeRegistran(){
        var result=service.finalizarSegunPlan(8L,19L,new FinalizarPlanRequest(true,List.of(23L)));
        assertEquals(3,result.series().size());
        assertTrue(result.series().stream().allMatch(s->s.rutinaEjercicioId()==21));
    }
    @Test void noPermiteConfirmarDosVeces(){
        service.finalizarSegunPlan(8L,19L,new FinalizarPlanRequest(true,List.of()));
        assertThrows(ApiException.class,()->service.finalizarSegunPlan(8L,19L,new FinalizarPlanRequest(true,List.of())));
    }
    @Test void rechazaEjerciciosAjenoYNoGuarda(){
        assertThrows(ApiException.class,()->service.finalizarSegunPlan(8L,19L,new FinalizarPlanRequest(true,List.of(999L))));
        verify(series,never()).saveAllAndFlush(anyList());
    }
    @Test void noConfirmaRutinaSinEjerciciosRealizados(){
        assertThrows(ApiException.class,()->service.finalizarSegunPlan(8L,19L,new FinalizarPlanRequest(true,List.of(21L,23L))));
        verify(series,never()).saveAllAndFlush(anyList());
    }
    @Test void registraObservacionDeUnEjercicioNoSegunPlan(){
        when(excepciones.saveAll(anyList())).thenAnswer(inv->inv.getArgument(0));
        var req=new FinalizarPlanRequest(true,List.of(23L),
            List.of(new com.gymflow.api.dto.ExcepcionEjercicioRequest(23L,"Dolor en la rodilla al bajar")));
        var result=service.finalizarSegunPlan(8L,19L,req);
        assertEquals("COMPLETADA",result.estado());
        verify(excepciones).saveAll(anyList());
    }
    @Test void rechazaObservacionDeEjercicioNoOmitido(){
        var req=new FinalizarPlanRequest(true,List.of(23L),
            List.of(new com.gymflow.api.dto.ExcepcionEjercicioRequest(21L,"No corresponde")));
        assertThrows(ApiException.class,()->service.finalizarSegunPlan(8L,19L,req));
    }
    @Test void noHabilitaEntrenamientoSinIngresoQr(){
        when(asistencias.findFirstByCliente_IdAndOrigenOrderByFechaHoraDesc(8L,"QR"))
            .thenReturn(Optional.empty());
        assertFalse(service.estadoAcceso(8L).permitido());
    }
    @Test void reconoceIngresoQrReciente(){
        Asistencia ingreso=new Asistencia();
        ingreso.setFechaHora(java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC).minusMinutes(5));
        when(asistencias.findFirstByCliente_IdAndOrigenOrderByFechaHoraDesc(8L,"QR"))
            .thenReturn(Optional.of(ingreso));
        assertTrue(service.estadoAcceso(8L).permitido());
    }
    @Test void requiereDeclaracionExplicita(){
        assertThrows(ApiException.class,()->service.finalizarSegunPlan(8L,19L,new FinalizarPlanRequest(false,List.of())));
        verify(series,never()).saveAllAndFlush(anyList());
    }
}
