package com.gymflow.api.dto;
import com.gymflow.api.model.enums.EstadoUsuario;
import jakarta.validation.constraints.NotNull;
public record CambiarEstadoRequest(@NotNull EstadoUsuario estado) {}
