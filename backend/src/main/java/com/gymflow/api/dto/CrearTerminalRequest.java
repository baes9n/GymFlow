package com.gymflow.api.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record CrearTerminalRequest(@NotBlank @Size(max=100) String nombre) {}
