package com.gymflow.api.repository;
import com.gymflow.api.model.MedidaCorporal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MedidaCorporalRepository extends JpaRepository<MedidaCorporal,Long> {
    Page<MedidaCorporal> findByCliente_Id(Long clienteId,Pageable pagina);
}
