package com.gymflow.api.dto;
public record NotificacionPreferenciasRequest(boolean correoActivo,boolean rutinas,
 boolean alimentacion,boolean pagos,boolean membresias,boolean entrenadores,boolean citas) {}
