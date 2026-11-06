package com.gymflow.api.dto;
import java.time.OffsetDateTime;
public record AccesoEntrenamientoResponse(boolean permitido,OffsetDateTime ultimoIngreso,
   OffsetDateTime validoHasta,String mensaje) {}
