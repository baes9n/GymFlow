package com.gymflow.api.repository;
import com.gymflow.api.model.Sesion;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SesionRepository extends JpaRepository<Sesion,Long> {
    Optional<Sesion> findByIdAndCliente_Id(Long id,Long clienteId);
    Page<Sesion> findByCliente_Id(Long clienteId,Pageable pagina);
    long countByCliente_IdAndEstado(Long clienteId,String estado);
    boolean existsByCliente_IdAndEstado(Long clienteId,String estado);
}
