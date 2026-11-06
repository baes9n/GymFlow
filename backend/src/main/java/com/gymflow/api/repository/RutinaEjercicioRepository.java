package com.gymflow.api.repository;
import com.gymflow.api.model.RutinaEjercicio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface RutinaEjercicioRepository extends JpaRepository<RutinaEjercicio,Long> {
    List<RutinaEjercicio> findByRutina_IdOrderByOrdenAsc(Long rutinaId);
}
