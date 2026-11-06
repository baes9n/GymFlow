package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record VerificarCuentaRequest(@NotBlank String token) {}
