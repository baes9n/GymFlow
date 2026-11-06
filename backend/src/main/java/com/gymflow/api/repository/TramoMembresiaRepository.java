package com.gymflow.api.repository;
import com.gymflow.api.model.TramoMembresia;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TramoMembresiaRepository extends JpaRepository<TramoMembresia,Long> {
    List<TramoMembresia> findByMembresia_IdOrderByInicioEnAsc(Long membresiaId);
    void deleteByMembresia_Id(Long membresiaId);
}
