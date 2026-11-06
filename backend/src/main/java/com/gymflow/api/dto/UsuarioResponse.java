package com.gymflow.api.dto;

import com.gymflow.api.model.Usuario;
import java.time.LocalDate;
import com.gymflow.api.model.enums.RolUsuario;
import com.gymflow.api.model.enums.EstadoUsuario;

public record UsuarioResponse(Long id, String nombre, String apellido, String correo,
        RolUsuario rol, EstadoUsuario estado, String telefono,
        String tipoDocumento, String numeroDocumento, String provincia, String ciudad, String direccion, String fotoUrl, LocalDate fechaNacimiento, boolean correoVerificado) {
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getApellido(),
                u.getCorreo(), u.getRol(), u.getEstado(), u.getTelefono(), u.getTipoDocumento(),
                u.getNumeroDocumento(),u.getProvincia(),u.getCiudad(),u.getDireccion(),
                u.getFotoToken()==null?null:"/api/public/avatar/"+u.getFotoToken(),u.getFechaNacimiento(),u.isCorreoVerificado());
    }
}
