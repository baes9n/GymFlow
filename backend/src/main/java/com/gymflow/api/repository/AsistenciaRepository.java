package com.gymflow.api.repository;

import com.gymflow.api.model.Asistencia;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Long>,
        JpaSpecificationExecutor<Asistencia> {
    boolean existsByCliente_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
            Long clienteId, OffsetDateTime inicio, OffsetDateTime fin);

    Page<Asistencia> findByCliente_Id(Long clienteId, Pageable pageable);

    long countByCliente_Id(Long clienteId);

    long countByCliente_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
            Long clienteId, OffsetDateTime inicio, OffsetDateTime fin);

    long countByFechaHoraGreaterThanEqualAndFechaHoraLessThan(
            OffsetDateTime inicio, OffsetDateTime fin);

    Optional<Asistencia> findFirstByCliente_IdOrderByFechaHoraDesc(Long clienteId);
    Optional<Asistencia> findFirstByCliente_IdAndOrigenOrderByFechaHoraDesc(Long clienteId,String origen);
}
