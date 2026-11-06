package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record DatosFacturacionRequest(
    @Pattern(regexp="CEDULA|RUC|PASAPORTE",message="Tipo de identificacion invalido") String tipoDocumento,
    @Size(max=20) String numeroDocumento,
    @Size(max=100) String provincia,
    @Size(max=120) String ciudad,
    @Size(max=240) String direccion,
    @Size(max=30) String telefono) {}
