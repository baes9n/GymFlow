package com.gymflow.api.repository;

import com.gymflow.api.model.Pago;
import java.util.Optional;
import java.util.List;
import java.time.OffsetDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagoRepository extends JpaRepository<Pago, Long> {
    List<Pago> findByProcesadoEnGreaterThanEqualAndProcesadoEnLessThan(OffsetDateTime from, OffsetDateTime until);
    Optional<Pago> findByIdempotenciaClave(String clave);
    Optional<Pago> findFirstByCliente_IdAndEstadoOrderByProcesadoEnDesc(Long clienteId, com.gymflow.api.model.enums.EstadoPago estado);
    Optional<Pago> findByIdAndCliente_Id(Long id, Long clienteId);
    Page<Pago> findByCliente_Id(Long clienteId, Pageable pageable);
}
