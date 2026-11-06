package com.gymflow.api.dto;
import com.gymflow.api.model.SerieRealizada;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
public record SerieRealizadaResponse(Long id,Long rutinaEjercicioId,Long ejercicioId,String ejercicio,
    int numeroSerie,int repeticiones,BigDecimal cargaKg,OffsetDateTime creadoEn) {
    public static SerieRealizadaResponse de(SerieRealizada s){return new SerieRealizadaResponse(
        s.getId(),s.getRutinaEjercicio().getId(),s.getRutinaEjercicio().getEjercicio().getId(),
        s.getRutinaEjercicio().getEjercicio().getNombre(),s.getNumeroSerie(),s.getRepeticiones(),
        s.getCargaKg(),s.getCreadoEn());}
}
