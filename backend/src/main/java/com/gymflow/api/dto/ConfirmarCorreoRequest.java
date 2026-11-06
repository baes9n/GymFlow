package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record ConfirmarCorreoRequest(@NotBlank String token) {}
