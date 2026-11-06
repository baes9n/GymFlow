package com.gymflow.api.repository;
import com.gymflow.api.model.EntrenadorCliente;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EntrenadorClienteRepository extends JpaRepository<EntrenadorCliente,Long> {
    Optional<EntrenadorCliente> findByEntrenador_IdAndCliente_Id(Long entrenadorId, Long clienteId);
    boolean existsByEntrenador_IdAndCliente_IdAndActivoTrue(Long entrenadorId,Long clienteId);
    Page<EntrenadorCliente> findByCliente_IdAndActivoTrue(Long clienteId,Pageable pageable);
    Page<EntrenadorCliente> findByEntrenador_IdAndActivoTrue(Long entrenadorId,Pageable pageable);
}
