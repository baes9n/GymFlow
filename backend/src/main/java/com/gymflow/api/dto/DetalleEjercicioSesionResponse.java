package com.gymflow.api.dto;
import java.math.BigDecimal;
public record DetalleEjercicioSesionResponse(Long rutinaEjercicioId,Long ejercicioId,String ejercicio,
    int orden,int seriesObjetivo,int repsObjetivo,BigDecimal cargaObjetivoKg,int descansoSeg,
    String indicaciones,String videoUrl,boolean segunPlan,int seriesRegistradas,String observacion) {}
