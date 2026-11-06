package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record EjercicioRequest(
    @NotBlank @Size(max=140) String nombre,
    @Size(max=4000) String descripcion,
    @NotBlank @Size(max=60) String grupoMuscular,
    @Size(max=100) String equipo,
    @Size(max=400) String videoUrl
) {}
