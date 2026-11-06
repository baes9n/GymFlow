package com.gymflow.api.service;

import com.gymflow.api.dto.CotizacionCambioResponse;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.model.enums.*;
import com.gymflow.api.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CotizadorCambioServiceTest {
    private final TramoMembresiaRepository tramos=mock(TramoMembresiaRepository.class);
    private final MembresiaRepository membresias=mock(MembresiaRepository.class);
    private final PlanRepository planes=mock(PlanRepository.class);
    private final PagoRepository pagos=mock(PagoRepository.class);
    private final CotizadorCambioService service=new CotizadorCambioService(tramos,membresias,planes,pagos);
    private final OffsetDateTime hoy=OffsetDateTime.parse("2026-10-28T12:00:00Z");
    Plan plan(long id,NivelMembresia nivel,String precio){
        Plan p=new Plan();ReflectionTestUtils.setField(p,"id",id);
        p.setNivel(nivel);p.setPrecioUsd(new BigDecimal(precio));p.setDuracionDias(30);p.setActivo(true);return p;
    }
    Membresia member(Plan p,OffsetDateTime inicio,OffsetDateTime fin){
        Membresia m=new Membresia();ReflectionTestUtils.setField(m,"id",4L);
        m.setPlan(p);m.setNivelContratado(p.getNivel());m.setEstado(EstadoMembresia.ACTIVA);
        m.setInicioEn(inicio);m.setVenceEn(fin);return m;
    }
    TramoMembresia tramo(Membresia m, OffsetDateTime inicio,OffsetDateTime fin,String precio,int meses){
        TramoMembresia t=new TramoMembresia();t.setMembresia(m);t.setInicioEn(inicio);t.setFinEn(fin);
        t.setValorUsd(new BigDecimal(precio));t.setPeriodoMeses(meses);return t;
    }
    @Test void mejoraSoloRestanteMantieneFechaYDescuentaValorYaPagado(){
        Plan basic=plan(1,NivelMembresia.BASIC,"20.00");Plan premium=plan(2,NivelMembresia.PREMIUM,"40.00");
        Membresia m=member(basic,hoy.minusDays(15),hoy.plusDays(15));
        when(tramos.findByMembresia_IdOrderByInicioEnAsc(4L))
            .thenReturn(List.of(tramo(m,hoy.minusDays(15),hoy.plusDays(15),"20.00",1)));
        CotizacionCambioResponse q=service.calcular(m,premium,1,ModalidadCambio.SOLO_RESTANTE,hoy).quote();
        assertEquals("MEJORA",q.tipoOperacion());assertEquals(new BigDecimal("10.00"),q.creditoAnteriorUsd());
        assertEquals(new BigDecimal("20.00"),q.costoNuevoPeriodoRestanteUsd());
        assertEquals(new BigDecimal("10.00"),q.totalUsd());
        assertEquals(0,q.diasAdicionales());assertEquals(m.getVenceEn(),q.venceDespues());
    }
    @Test void mejoraConExtensionSumaUnPeriodoCompleto(){
        Plan basic=plan(1,NivelMembresia.BASIC,"20.00");Plan premium=plan(2,NivelMembresia.PREMIUM,"40.00");
        Membresia m=member(basic,hoy.minusDays(15),hoy.plusDays(15));
        when(tramos.findByMembresia_IdOrderByInicioEnAsc(4L))
            .thenReturn(List.of(tramo(m,hoy.minusDays(15),hoy.plusDays(15),"20.00",1)));
        CotizacionCambioResponse q=service.calcular(m,premium,1,ModalidadCambio.EXTENDER,hoy).quote();
        assertEquals(new BigDecimal("50.00"),q.totalUsd());
        assertEquals(30,q.diasAdicionales());assertEquals(hoy.plusDays(45),q.venceDespues());
    }
    @Test void renovacionNoCobraMejoraYExtiendeDesdeVencimiento(){
        Plan basic=plan(1,NivelMembresia.BASIC,"20.00");
        Membresia m=member(basic,hoy.minusDays(15),hoy.plusDays(15));
        CotizacionCambioResponse q=service.calcular(m,basic,3,null,hoy).quote();
        assertEquals("RENOVACION",q.tipoOperacion());assertEquals(new BigDecimal("57.00"),q.totalUsd());
        assertEquals(90,q.diasAdicionales());assertEquals(hoy.plusDays(105),q.venceDespues());
    }
    @Test void descuentoOriginalSeRespetaEnUnTramoFuturo(){
        Plan basic=plan(1,NivelMembresia.BASIC,"20.00");Plan premium=plan(2,NivelMembresia.PREMIUM,"40.00");
        Membresia m=member(basic,hoy.minusDays(15),hoy.plusDays(105));
        TramoMembresia actual=tramo(m,hoy.minusDays(15),hoy.plusDays(15),"20.00",1);
        TramoMembresia futuro=tramo(m,hoy.plusDays(15),hoy.plusDays(105),"57.00",3);
        when(tramos.findByMembresia_IdOrderByInicioEnAsc(4L)).thenReturn(List.of(actual,futuro));
        CotizacionCambioResponse q=service.calcular(m,premium,1,ModalidadCambio.SOLO_RESTANTE,hoy).quote();
        assertEquals(new BigDecimal("67.00"),q.totalUsd()); // 10 (actual) + 57 (futuro)
        assertEquals(hoy.plusDays(105),q.venceDespues());
    }
    @Test void descensoSeBloqueaYAltaNuevaCobraPrecioCompleto(){
        Plan basic=plan(1,NivelMembresia.BASIC,"20.00");Plan premium=plan(2,NivelMembresia.PREMIUM,"40.00");
        Membresia m=member(premium,hoy.minusDays(1),hoy.plusDays(15));
        assertThrows(ApiException.class,()->service.calcular(m,basic,1,null,hoy));
        assertEquals(new BigDecimal("40.00"),service.calcular(null,premium,1,null,hoy).quote().totalUsd());
    }
}
