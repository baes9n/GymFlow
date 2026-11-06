package com.gymflow.api.dto;
import com.gymflow.api.model.Sesion;
import java.time.OffsetDateTime;
import java.util.List;
public record SesionResponse(Long id,Long clienteId,Long asignacionRutinaId,Long rutinaId,
    String nombreRutina,String estado,OffsetDateTime iniciadaEn,OffsetDateTime finalizadaEn,
    String notas,String modoRegistro,List<SerieRealizadaResponse> series){
    public static SesionResponse de(Sesion s){return new SesionResponse(s.getId(),s.getCliente().getId(),
        s.getAsignacion().getId(),s.getAsignacion().getRutina().getId(),
        s.getAsignacion().getRutina().getNombre(),s.getEstado(),s.getIniciadaEn(),
        s.getFinalizadaEn(),s.getNotas(),s.getModoRegistro(),s.getSeries().stream().map(SerieRealizadaResponse::de).toList());}
}
