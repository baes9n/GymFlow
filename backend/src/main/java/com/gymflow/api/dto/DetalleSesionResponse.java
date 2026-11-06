package com.gymflow.api.dto;
import java.util.List;
public record DetalleSesionResponse(SesionResponse sesion,List<DetalleEjercicioSesionResponse> ejercicios) {}
