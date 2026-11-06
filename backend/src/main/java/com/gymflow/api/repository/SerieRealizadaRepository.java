package com.gymflow.api.repository;
import com.gymflow.api.model.SerieRealizada;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface SerieRealizadaRepository extends JpaRepository<SerieRealizada,Long> {
    boolean existsBySesion_IdAndRutinaEjercicio_IdAndNumeroSerie(Long sesionId,Long rutinaEjercicioId,int numero);
    @Query("select s from SerieRealizada s where s.sesion.cliente.id = :clienteId "
        + "and s.rutinaEjercicio.ejercicio.id = :ejercicioId and s.sesion.estado = 'COMPLETADA' "
        + "order by s.sesion.finalizadaEn desc, s.id desc")
    List<SerieRealizada> puntosEjercicio(@Param("clienteId") Long clienteId,
          @Param("ejercicioId") Long ejercicioId,Pageable limite);
}
