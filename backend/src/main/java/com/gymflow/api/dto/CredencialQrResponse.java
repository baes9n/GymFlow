package com.gymflow.api.dto;
import java.time.OffsetDateTime;
public record CredencialQrResponse(String imagenBase64,OffsetDateTime expiraEn,int duracionSegundos){}
