package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.model.enums.*;
import com.gymflow.api.repository.*;
import java.math.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CotizadorCambioService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final TramoMembresiaRepository tramos;
    private final MembresiaRepository membresias;
    private final PlanRepository planes;
    private final PagoRepository pagos;
    public CotizadorCambioService(TramoMembresiaRepository tramos, MembresiaRepository membresias,
           PlanRepository planes, PagoRepository pagos){this.tramos=tramos;this.membresias=membresias;this.planes=planes;this.pagos=pagos;}

    static BigDecimal money(BigDecimal n){return n.setScale(2,RoundingMode.HALF_UP);}
    private static long seconds(OffsetDateTime a,OffsetDateTime b){return Math.max(0,ChronoUnit.SECONDS.between(a,b));}
    private static BigDecimal prorate(BigDecimal cost,long elapsed,long all){
        if(all<=0||elapsed<=0)return ZERO;
        return cost.multiply(BigDecimal.valueOf(elapsed)).divide(BigDecimal.valueOf(all), 6,RoundingMode.HALF_UP);
    }
    public static boolean vigente(Membresia m,OffsetDateTime now){return m!=null && m.getEstado()==EstadoMembresia.ACTIVA && m.getVenceEn().isAfter(now);}
    public record Calculo(CotizacionCambioResponse quote, List<TramoMembresia> restantes){}

    @Transactional(readOnly=true)
    public CotizacionCambioResponse consultar(Long clienteId,Long planId,Integer meses,ModalidadCambio modo){
        Plan plan=planes.findById(planId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Membresía no encontrada"));
        Membresia actual=membresias.findByCliente_Id(clienteId).orElse(null);
        return calcular(actual,plan,meses,modo,OffsetDateTime.now(ZoneOffset.UTC)).quote();
    }
    public Calculo calcular(Membresia actual,Plan plan,Integer meses,ModalidadCambio modo,OffsetDateTime now){
        if(!plan.isActivo())throw new ApiException(HttpStatus.CONFLICT,"Membresía no disponible");
        CotizacionMembresia nuevo=CotizacionMembresia.calcular(plan,meses);
        boolean activo=vigente(actual,now);
        boolean mejora=activo&&plan.getNivel().jerarquia()>actual.getNivelContratado().jerarquia();
        boolean renovacion=activo&&actual.getPlan().getId().equals(plan.getId());
        if(activo&&!mejora&&!renovacion)
            throw new ApiException(HttpStatus.CONFLICT,"Solo puedes mejorar tu membresía o renovarla. El descenso está disponible después del vencimiento.");
        ModalidadCambio modalidad=mejora?(modo==null?ModalidadCambio.SOLO_RESTANTE:modo):ModalidadCambio.EXTENDER;
        String tipo=mejora?"MEJORA":renovacion?"RENOVACION":"ALTA";
        BigDecimal nuevoRestante=ZERO,credito=ZERO,diferencia=ZERO;
        List<TramoMembresia> restantes=List.of(); boolean estimado=false;
        if(mejora){
            restantes=tramos.findByMembresia_IdOrderByInicioEnAsc(actual.getId()).stream()
                .filter(t->t.getFinEn().isAfter(now)).toList();
            if(restantes.isEmpty()){
                // Compatibilidad con membresías activadas antes de V17. Se usa el último
                // precio realmente pagado por día cuando existe un pago aprobado.
                // Si faltan históricos, se estima usando el precio del plan vigente.
                var ultimo=pagos.findFirstByCliente_IdAndEstadoOrderByProcesadoEnDesc(actual.getCliente().getId(),EstadoPago.APROBADO);
                int mesesPrev=ultimo.map(Pago::getPeriodoMeses).orElse(1);
                BigDecimal pagado=ultimo.map(Pago::getImporteUsd).orElse(actual.getPlan().getPrecioUsd());
                int dias=ultimo.map(Pago::getDiasContratados).orElse(30);
                if(dias==0) dias=30;
                // El pago anterior pudo ser una mejora sin período adicional.
                if(ultimo.isPresent()&&"MEJORA".equals(ultimo.get().getTipoOperacion())){
                    pagado=actual.getPlan().getPrecioUsd();mesesPrev=1;dias=30;
                }
                long rem=seconds(now,actual.getVenceEn());
                BigDecimal valor=pagado.multiply(BigDecimal.valueOf(rem))
                    .divide(BigDecimal.valueOf(dias*86400L),6,RoundingMode.HALF_UP);
                TramoMembresia t=new TramoMembresia();t.setMembresia(actual);t.setInicioEn(now);
                t.setFinEn(actual.getVenceEn());t.setValorUsd(valor.max(BigDecimal.ZERO));t.setPeriodoMeses(mesesPrev);
                restantes=List.of(t);estimado=true;
            }
            for(TramoMembresia t:restantes){
                long all=seconds(t.getInicioEn(),t.getFinEn());
                long rem=seconds(now.isAfter(t.getInicioEn())?now:t.getInicioEn(),t.getFinEn());
                if(rem==0)continue;
                BigDecimal pagadoResto=prorate(t.getValorUsd(),rem,all);
                BigDecimal precioObjetivoDia=CotizacionMembresia.calcular(plan,t.getPeriodoMeses()).totalUsd()
                    .divide(BigDecimal.valueOf(t.getPeriodoMeses()*30L),8,RoundingMode.HALF_UP);
                BigDecimal nuevoResto=precioObjetivoDia.multiply(BigDecimal.valueOf(rem))
                    .divide(BigDecimal.valueOf(86400),6,RoundingMode.HALF_UP);
                credito=credito.add(pagadoResto);
                nuevoRestante=nuevoRestante.add(nuevoResto);
            }
            credito=money(credito);nuevoRestante=money(nuevoRestante);
            diferencia=money(nuevoRestante.subtract(credito).max(BigDecimal.ZERO));
        }
        int diasExtra=(!mejora || modalidad==ModalidadCambio.EXTENDER)?nuevo.dias():0;
        BigDecimal importeExtra=diasExtra==0?ZERO:nuevo.totalUsd();
        BigDecimal total=money(diferencia.add(importeExtra));
        OffsetDateTime antes=activo?actual.getVenceEn():null;
        OffsetDateTime despues=(activo?actual.getVenceEn():now).plusDays(diasExtra);
        long diasRestantes=activo?((seconds(now,actual.getVenceEn())+86399)/86400):0;
        CotizacionCambioResponse q=new CotizacionCambioResponse(plan.getId(),tipo,modalidad,
            nuevo.meses(),diasRestantes,diasExtra,nuevoRestante,credito,diferencia,
            importeExtra,total,antes,despues,estimado);
        return new Calculo(q,restantes);
    }
    public void asegurarCreditoPrevio(Membresia actual,OffsetDateTime ahora){
        if(!vigente(actual,ahora)||!tramos.findByMembresia_IdOrderByInicioEnAsc(actual.getId()).isEmpty())return;
        var ultimo=pagos.findFirstByCliente_IdAndEstadoOrderByProcesadoEnDesc(actual.getCliente().getId(),EstadoPago.APROBADO);
        int dias=ultimo.map(Pago::getDiasContratados).orElse(30);
        if(dias<=0)dias=30;
        int meses=ultimo.map(Pago::getPeriodoMeses).orElse(1);
        BigDecimal valor=ultimo.map(Pago::getImporteUsd).orElse(actual.getPlan().getPrecioUsd());
        if(ultimo.isPresent()&&"MEJORA".equals(ultimo.get().getTipoOperacion())){
           valor=actual.getPlan().getPrecioUsd();meses=1;dias=30;
        }
        long secs=seconds(ahora,actual.getVenceEn());
        guardar(actual,ahora,actual.getVenceEn(),
            valor.multiply(BigDecimal.valueOf(secs)).divide(BigDecimal.valueOf(dias*86400L),6,RoundingMode.HALF_UP),meses);
    }
    public void limpiarSiVencida(Membresia actual,OffsetDateTime ahora){
        if(actual!=null&&!vigente(actual,ahora)){tramos.deleteByMembresia_Id(actual.getId());tramos.flush();}
    }
    /** Transición de saldo: únicamente llamar en transacción y tras aprobar el pago. */
    public void aplicar(Membresia actual,Plan plan,CotizacionCambioResponse quote,
        List<TramoMembresia> anteriores,OffsetDateTime now){
        if("MEJORA".equals(quote.tipoOperacion())){
            tramos.deleteByMembresia_Id(actual.getId());
            tramos.flush();
            // Los tramos futuros conservan el descuento originalmente contratado.
            for(TramoMembresia previo:anteriores){
                OffsetDateTime desde=previo.getInicioEn().isAfter(now)?previo.getInicioEn():now;
                if(!previo.getFinEn().isAfter(desde))continue;
                long rem=seconds(desde,previo.getFinEn());
                BigDecimal base=CotizacionMembresia.calcular(plan,previo.getPeriodoMeses()).totalUsd();
                BigDecimal valor=base.multiply(BigDecimal.valueOf(rem))
                  .divide(BigDecimal.valueOf(previo.getPeriodoMeses()*30L*86400L),6,RoundingMode.HALF_UP);
                guardar(actual,desde,previo.getFinEn(),valor,previo.getPeriodoMeses());
            }
        }
        if(quote.diasAdicionales()>0){
            OffsetDateTime desde=quote.venceAntes()==null?now:quote.venceAntes();
            guardar(actual,desde,quote.venceDespues(),quote.periodoAdicionalUsd(),quote.mesesAdicionales());
        }
    }
    private void guardar(Membresia m,OffsetDateTime desde,OffsetDateTime fin,BigDecimal valor,int meses){
        TramoMembresia t=new TramoMembresia();t.setMembresia(m);t.setInicioEn(desde);
        t.setFinEn(fin);t.setValorUsd(valor);t.setPeriodoMeses(meses);tramos.save(t);
    }
}
