package com.gymflow.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** El cliente declara que completo los ejercicios NO incluidos en omitidos.
 * No recibe series, repeticiones ni cargas: las establece el entrenador. */
public record FinalizarPlanRequest(
        @NotNull Boolean confirmaRealizacion,
        @NotNull @Size(max=30) List<@NotNull Long> ejerciciosOmitidosIds,
        @Size(max=30) List<@Valid ExcepcionEjercicioRequest> observacionesEjercicios) {
    // Compatibilidad con scripts y pruebas de las etapas anteriores.
    public FinalizarPlanRequest(Boolean confirmaRealizacion,List<Long> ejerciciosOmitidosIds){
        this(confirmaRealizacion,ejerciciosOmitidosIds,List.of());
    }
}
