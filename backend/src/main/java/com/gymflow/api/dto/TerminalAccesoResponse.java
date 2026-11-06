package com.gymflow.api.dto;
import com.gymflow.api.model.TerminalAcceso;
import java.time.OffsetDateTime;
public record TerminalAccesoResponse(Long id,String nombre,boolean activa,OffsetDateTime creadaEn,OffsetDateTime ultimoUsoEn){
 public static TerminalAccesoResponse de(TerminalAcceso t){return new TerminalAccesoResponse(t.getId(),t.getNombre(),t.isActiva(),t.getCreadaEn(),t.getUltimoUsoEn());}
}
