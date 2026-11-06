package com.gymflow.api.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

/** Registro rápido. Los datos fiscales se solicitan únicamente al contratar. */
public record RegistroClienteRequest(
    @NotBlank @Size(max=120) String nombre,
    @NotBlank @Size(max=120) String apellido,
    @NotBlank @Email @Size(max=254) String correo,
    @NotBlank @Size(min=12,max=64) String password,
    @NotNull @Past LocalDate fechaNacimiento
) {}
