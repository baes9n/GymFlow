package com.gymflow.api.dto;
import com.gymflow.api.model.Membresia;
import java.time.OffsetDateTime;
public record MembresiaClienteResponse(Long clienteId,String nombre,String apellido,String correo,
    String nivel,String plan,String estado,OffsetDateTime venceEn) {
    public static MembresiaClienteResponse de(Membresia m) {
        var u=m.getCliente();
        return new MembresiaClienteResponse(u.getId(),u.getNombre(),u.getApellido(),u.getCorreo(),
            m.getNivelContratado().name(),m.getPlan().getNombre(),m.getEstado().name(),m.getVenceEn());
    }
}
