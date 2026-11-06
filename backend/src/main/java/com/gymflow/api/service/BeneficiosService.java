package com.gymflow.api.service;

import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.Membresia;
import com.gymflow.api.model.enums.EstadoMembresia;
import com.gymflow.api.model.enums.NivelMembresia;
import com.gymflow.api.repository.MembresiaRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Fuente central de autorización por beneficios; el cliente nunca decide su categoría. */
@Service
public class BeneficiosService {
    private final MembresiaRepository repo;
    public BeneficiosService(MembresiaRepository repo) { this.repo=repo; }
    public NivelMembresia nivelVigente(Long clienteId) {
        Membresia m=repo.findByCliente_Id(clienteId).orElseThrow(() ->
            new ApiException(HttpStatus.CONFLICT,"Necesitas una membresía vigente"));
        OffsetDateTime ahora=OffsetDateTime.now(ZoneOffset.UTC);
        if(m.getEstado()!=EstadoMembresia.ACTIVA || m.getInicioEn().isAfter(ahora) || !m.getVenceEn().isAfter(ahora))
            throw new ApiException(HttpStatus.CONFLICT,"Tu membresía no está vigente");
        return m.getNivelContratado();
    }
    public void requiereEntrenador(Long clienteId) {
        if (!nivelVigente(clienteId).permiteEntrenador())
            throw new ApiException(HttpStatus.FORBIDDEN,"Las rutinas y entrenadores requieren Plus o Premium");
    }
    public OffsetDateTime vencimiento(Long clienteId) {
        nivelVigente(clienteId);
        return repo.findByCliente_Id(clienteId).orElseThrow().getVenceEn();
    }
    public void requierePremium(Long clienteId) {
        if (!nivelVigente(clienteId).permitePremium())
            throw new ApiException(HttpStatus.FORBIDDEN,"Este servicio requiere membresía Premium");
    }
}
