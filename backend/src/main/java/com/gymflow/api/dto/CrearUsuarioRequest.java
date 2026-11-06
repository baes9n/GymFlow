package com.gymflow.api.dto;

import com.gymflow.api.model.enums.RolUsuario;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CrearUsuarioRequest(
        @NotBlank @Size(max=120) String nombre,
        @NotBlank @Size(max=120) String apellido,
        @NotBlank @Email @Size(max=254) String correo,
        @NotBlank @Size(min=12, max=64) String password,
        @NotNull RolUsuario rol,
        @Size(max=30) String telefono,
        @Pattern(regexp="CEDULA|RUC|PASAPORTE") String tipoDocumento,
        @Size(max=20) String numeroDocumento,
        @Size(max=100) String provincia,
        @Size(max=120) String ciudad,
        @Size(max=240) String direccion,
        @Past LocalDate fechaNacimiento
) {}
