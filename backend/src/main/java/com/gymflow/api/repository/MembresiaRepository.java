package com.gymflow.api.repository;

import com.gymflow.api.model.Membresia;
import java.util.Optional;
import java.time.OffsetDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface MembresiaRepository extends JpaRepository<Membresia, Long> {
    @Query(value="SELECT nivel_contratado,COUNT(*) FROM membresia WHERE estado='ACTIVA' AND inicio_en <= now() AND vence_en > now() GROUP BY nivel_contratado",nativeQuery=true)
    List<Object[]> resumenVigentes();
    @Query("""
       SELECT m FROM Membresia m JOIN m.cliente c
       WHERE m.estado = :estado
       AND m.inicioEn <= :ahora AND m.venceEn > :ahora
       AND (:nivel IS NULL OR m.nivelContratado = :nivel)
       AND (:buscar = '' OR LOWER(c.nombre) LIKE :buscar OR LOWER(c.apellido) LIKE :buscar OR LOWER(c.correo) LIKE :buscar)
       """)
    Page<Membresia> findActivas(com.gymflow.api.model.enums.EstadoMembresia estado,OffsetDateTime ahora,
        com.gymflow.api.model.enums.NivelMembresia nivel, String buscar, Pageable pageable);
    @Query("select m from Membresia m where m.estado=:estado and m.venceEn>=:desde and m.venceEn<:hasta")
    Page<Membresia> porVencer(com.gymflow.api.model.enums.EstadoMembresia estado,
        OffsetDateTime desde,OffsetDateTime hasta,Pageable pageable);
    Optional<Membresia> findByCliente_Id(Long clienteId);
    Page<Membresia> findByCliente_Id(Long clienteId, Pageable pageable);
}
