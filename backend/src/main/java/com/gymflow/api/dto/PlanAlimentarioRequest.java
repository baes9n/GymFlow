package com.gymflow.api.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
public record PlanAlimentarioRequest(
 @NotBlank @Size(max=120) String titulo,
 @NotBlank @Size(max=300) String objetivo,
 @Size(max=1600) String indicaciones,
 @NotEmpty @Size(max=36) List<@Valid Comida> comidas) {
 public record Comida(@Min(1) @Max(7) int dia,
  @NotBlank String momento,
  @NotBlank @Size(max=500) String descripcion) {}
}
