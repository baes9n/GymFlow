package com.gymflow.api.dto;
import com.gymflow.api.model.SerieRealizada;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
public record PuntoProgresoResponse(Long sesionId,Long ejercicioId,OffsetDateTime fecha,
     int repeticiones,BigDecimal cargaKg,int numeroSerie){
    public static PuntoProgresoResponse de(SerieRealizada s){return new PuntoProgresoResponse(
        s.getSesion().getId(),s.getRutinaEjercicio().getEjercicio().getId(),
        s.getSesion().getFinalizadaEn(),s.getRepeticiones(),s.getCargaKg(),s.getNumeroSerie());}
}
