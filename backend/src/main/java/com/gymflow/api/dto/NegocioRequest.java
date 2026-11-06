package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
public record NegocioRequest(
 @NotBlank @Size(max=150) String nombreComercial,
 @Size(max=180) String razonSocial,
 @Pattern(regexp="^$|[0-9]{13}",message="RUC debe tener 13 digitos") String ruc,
 @Size(max=240) String direccion, @Size(max=100) String provincia,
 @Size(max=120) String ciudad, @Size(max=30) String telefono,
 @Email @Size(max=254) String correo) {}
