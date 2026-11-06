package com.gymflow.api.service;

import com.gymflow.api.dto.CotizacionMembresia;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.Membresia;
import com.gymflow.api.model.Plan;
import com.gymflow.api.model.enums.EstadoMembresia;
import com.gymflow.api.model.enums.NivelMembresia;
import com.gymflow.api.repository.MembresiaRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NivelesMembresiaTest {
    private Plan plan(NivelMembresia nivel, String precio) {
        Plan p=new Plan();p.setNivel(nivel);p.setPrecioUsd(new BigDecimal(precio));p.setDuracionDias(30);
        return p;
    }
    @Test void preciosYPeriodos(){
        Plan p=plan(NivelMembresia.PLUS,"40.00");
        assertEquals(new BigDecimal("40.00"),CotizacionMembresia.calcular(p,1).totalUsd());
        assertEquals(new BigDecimal("114.00"),CotizacionMembresia.calcular(p,3).totalUsd());
        assertEquals(new BigDecimal("408.00"),CotizacionMembresia.calcular(p,12).totalUsd());
        assertEquals(360,CotizacionMembresia.calcular(p,12).dias());
        assertThrows(ApiException.class,()->CotizacionMembresia.calcular(p,2));
    }
    @Test void pagosLegadosMantienenDias(){
        Plan p=plan(NivelMembresia.LEGACY,"19.99");p.setDuracionDias(45);
        assertEquals(45,CotizacionMembresia.calcular(p,null).dias());
        assertThrows(ApiException.class,()->CotizacionMembresia.calcular(p,3));
    }
    @Test void basicNoAdmiteEntrenadoresNiServiciosPremium(){
        MembresiaRepository repo=mock(MembresiaRepository.class);
        Membresia m=new Membresia();m.setNivelContratado(NivelMembresia.BASIC);
        m.setEstado(EstadoMembresia.ACTIVA);
        m.setInicioEn(OffsetDateTime.now(ZoneOffset.UTC).minusDays(1));
        m.setVenceEn(OffsetDateTime.now(ZoneOffset.UTC).plusDays(15));
        when(repo.findByCliente_Id(1L)).thenReturn(Optional.of(m));
        BeneficiosService b=new BeneficiosService(repo);
        assertThrows(ApiException.class,()->b.requiereEntrenador(1L));
        m.setNivelContratado(NivelMembresia.PLUS);
        assertDoesNotThrow(()->b.requiereEntrenador(1L));
        assertThrows(ApiException.class,()->b.requierePremium(1L));
        m.setNivelContratado(NivelMembresia.PREMIUM);
        assertDoesNotThrow(()->b.requierePremium(1L));
    }
}
