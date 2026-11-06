package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record SolicitarCorreoRequest(@NotBlank String password,
 @NotBlank @Email @Size(max=254) String nuevoCorreo) {}
