package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.repository.MembresiaRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MembresiaService {
    private final MembresiaRepository membresias;
    public MembresiaService(MembresiaRepository membresias) { this.membresias = membresias; }

    @Transactional(readOnly = true)
    public java.util.Map<String,Long> resumen() {
        var conteos = new java.util.LinkedHashMap<String,Long>();
        for(String nivel:java.util.List.of("BASIC","PLUS","PREMIUM","LEGACY")) conteos.put(nivel,0L);
        for(Object[] fila:membresias.resumenVigentes()) conteos.put((String)fila[0],((Number)fila[1]).longValue());
        return conteos;
    }

    @Transactional(readOnly = true)
    public Page<MembresiaClienteResponse> clientesVigentes(String nivel,String buscar,int pagina,int tamano){
        com.gymflow.api.model.enums.NivelMembresia filtro=null;
        if(nivel!=null&&!nivel.isBlank()){
            try { filtro=com.gymflow.api.model.enums.NivelMembresia.valueOf(nivel.toUpperCase(java.util.Locale.ROOT)); }
            catch(IllegalArgumentException ex){throw new com.gymflow.api.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,"Nivel no valido");}
        }
        String texto=buscar==null?"":buscar.strip().toLowerCase(java.util.Locale.ROOT);
        if(texto.length()>100)throw new com.gymflow.api.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,"Busqueda demasiado larga");
        return membresias.findActivas(com.gymflow.api.model.enums.EstadoMembresia.ACTIVA,OffsetDateTime.now(ZoneOffset.UTC), filtro,
            texto.isEmpty()?"":"%"+texto+"%", PlanService.paginacion(pagina,tamano))
            .map(MembresiaClienteResponse::de);
    }

    @Transactional(readOnly = true)
    public MiMembresiaResponse miMembresia(Long clienteId) {
        var ahora = OffsetDateTime.now(ZoneOffset.UTC);
        return membresias.findByCliente_Id(clienteId)
                .map(m -> new MiMembresiaResponse(true, MembresiaResponse.de(m, ahora)))
                .orElseGet(() -> new MiMembresiaResponse(false, null));
    }

    @Transactional(readOnly = true)
    public Page<MembresiaResponse> listar(Long clienteId, int pagina, int tamano) {
        var pageable = PlanService.paginacion(pagina, tamano);
        var ahora = OffsetDateTime.now(ZoneOffset.UTC);
        return (clienteId == null ? membresias.findAll(pageable)
                : membresias.findByCliente_Id(clienteId, pageable))
                .map(m -> MembresiaResponse.de(m, ahora));
    }
}
