package com.gymflow.api.repository;
import com.gymflow.api.model.SesionExcepcion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SesionExcepcionRepository extends JpaRepository<SesionExcepcion,Long> {
    List<SesionExcepcion> findBySesion_Id(Long sesionId);
}
