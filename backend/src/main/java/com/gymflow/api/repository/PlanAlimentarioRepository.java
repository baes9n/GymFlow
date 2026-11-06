package com.gymflow.api.repository;
import com.gymflow.api.model.PlanAlimentario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PlanAlimentarioRepository extends JpaRepository<PlanAlimentario,Long> {
 Optional<PlanAlimentario> findFirstByCliente_IdAndActivoTrue(Long id);
 List<PlanAlimentario> findTop15ByCliente_IdAndOcultoFalseOrderByCreadoEnDesc(Long id);
}
