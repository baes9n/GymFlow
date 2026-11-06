package com.gymflow.api.repository;

import com.gymflow.api.model.Plan;
import com.gymflow.api.model.enums.NivelMembresia;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlanRepository extends JpaRepository<Plan, Long> {
    List<Plan> findByNivelNotOrderByPrecioUsdAsc(NivelMembresia nivel);
    @Query("select p from Plan p where p.nivel = :nivel and lower(p.nombre) like concat('%',lower(:buscar),'%')")
    Page<Plan> listarLegados(@Param("nivel") com.gymflow.api.model.enums.NivelMembresia nivel,
                              @Param("buscar") String buscar, Pageable pageable);
    Optional<Plan> findByNombreIgnoreCase(String nombre);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @Query("""
        select p from Plan p
        where (:soloActivos = false or p.activo = true)
          and lower(p.nombre) like concat('%', lower(:busqueda), '%')
        """)
    Page<Plan> buscar(@Param("soloActivos") boolean soloActivos,
                      @Param("busqueda") String busqueda, Pageable pageable);
}
