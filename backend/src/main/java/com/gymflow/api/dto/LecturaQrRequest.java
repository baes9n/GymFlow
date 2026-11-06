package com.gymflow.api.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record LecturaQrRequest(@NotBlank @Size(min=32,max=200) String codigo){}
