package com.gymflow.api.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
public record ActualizarPerfilRequest(
 @NotBlank @Size(max=120) String nombre,
 @NotBlank @Size(max=120) String apellido,
 @Size(max=30) String telefono,
 @Size(max=12) String tipoDocumento,
 @Size(max=20) String numeroDocumento,
 @Size(max=100) String provincia,
 @Size(max=120) String ciudad,
 @Size(max=240) String direccion,
 @Past LocalDate fechaNacimiento) {}
