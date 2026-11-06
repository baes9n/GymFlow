package com.gymflow.api.dto;
import com.gymflow.api.model.MedidaCorporal;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
public record MedidaCorporalResponse(Long id,BigDecimal pesoKg,BigDecimal alturaCm,
    BigDecimal cinturaCm,String observacion,OffsetDateTime registradaEn){
    public static MedidaCorporalResponse de(MedidaCorporal m){return new MedidaCorporalResponse(
        m.getId(),m.getPesoKg(),m.getAlturaCm(),m.getCinturaCm(),m.getObservacion(),m.getRegistradaEn());}
}
