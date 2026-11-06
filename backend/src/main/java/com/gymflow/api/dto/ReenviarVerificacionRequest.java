package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record ReenviarVerificacionRequest(@NotBlank @Email @Size(max=254) String correo) {}
