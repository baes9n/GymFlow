package com.gymflow.api.dto;

import com.gymflow.api.model.EntrenadorCliente;
import java.time.OffsetDateTime;

/** Datos del vínculo para el administrador y el entrenador asignado.
 * Los nombres provienen de la relación autorizada, sin requerir el directorio de usuarios. */
public record RelacionEntrenadorResponse(
    Long id,
    Long entrenadorId,
    Long clienteId,
    boolean activo,
    OffsetDateTime asignadoEn,
    OffsetDateTime desasignadoEn,
    String clienteNombre,
    String clienteApellido,
    String clienteCorreo,
    String clienteFotoUrl,
    String entrenadorNombre
) {
    public static RelacionEntrenadorResponse de(EntrenadorCliente r) {
        return new RelacionEntrenadorResponse(
            r.getId(), r.getEntrenador().getId(), r.getCliente().getId(),
            r.isActivo(), r.getAsignadoEn(), r.getDesasignadoEn(),
            r.getCliente().getNombre(), r.getCliente().getApellido(),
            r.getCliente().getCorreo(), r.getCliente().getFotoToken()==null?null:"/api/public/avatar/"+r.getCliente().getFotoToken(), r.getEntrenador().getNombre()
        );
    }
}
