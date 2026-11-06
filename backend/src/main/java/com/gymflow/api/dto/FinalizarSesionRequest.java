package com.gymflow.api.dto;
import jakarta.validation.constraints.Size;
public record FinalizarSesionRequest(@Size(max=1000) String notas) {}
