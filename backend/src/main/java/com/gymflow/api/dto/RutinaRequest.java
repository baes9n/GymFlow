package com.gymflow.api.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
public record RutinaRequest(
    @NotBlank @Size(max=140) String nombre,
    @Size(max=1000) String descripcion,
    @NotEmpty @Size(max=30) List<@NotNull @Valid RutinaEjercicioRequest> ejercicios
) {}
