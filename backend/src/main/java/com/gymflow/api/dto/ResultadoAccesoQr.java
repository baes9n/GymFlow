package com.gymflow.api.dto;
import java.time.OffsetDateTime;
public record ResultadoAccesoQr(String estado,String nombreCliente,OffsetDateTime fechaHora,Long asistenciaId){}
