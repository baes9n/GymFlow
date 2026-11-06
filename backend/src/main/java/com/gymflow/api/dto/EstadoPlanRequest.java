package com.gymflow.api.dto;

import jakarta.validation.constraints.NotNull;
public record EstadoPlanRequest(@NotNull Boolean activo) {}
