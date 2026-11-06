package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record CambiarPasswordRequest(@NotBlank String actual,
 @NotBlank @Size(min=10,max=72) String nueva) {}
