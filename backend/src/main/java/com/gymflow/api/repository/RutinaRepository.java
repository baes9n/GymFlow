package com.gymflow.api.repository;
import com.gymflow.api.model.Rutina;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
public interface RutinaRepository extends JpaRepository<Rutina,Long> {
    Page<Rutina> findByEntrenador_Id(Long entrenadorId,Pageable pageable);
    Page<Rutina> findByEntrenador_IdAndActivaTrue(Long entrenadorId,Pageable pageable);
    Optional<Rutina> findByIdAndEntrenador_Id(Long id,Long entrenadorId);
}
