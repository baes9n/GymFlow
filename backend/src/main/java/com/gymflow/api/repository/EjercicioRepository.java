package com.gymflow.api.repository;
import com.gymflow.api.model.Ejercicio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface EjercicioRepository extends JpaRepository<Ejercicio,Long> {
    @Query("select e from Ejercicio e where e.activo = true and (:buscar = '' or lower(e.nombre) like lower(concat('%', :buscar, '%')) or lower(e.grupoMuscular) like lower(concat('%', :buscar, '%')))")
    Page<Ejercicio> buscarActivos(@Param("buscar") String buscar, Pageable pageable);
}
