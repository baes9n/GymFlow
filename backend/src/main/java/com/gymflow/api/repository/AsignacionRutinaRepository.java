package com.gymflow.api.repository;
import com.gymflow.api.model.AsignacionRutina;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface AsignacionRutinaRepository extends JpaRepository<AsignacionRutina,Long> {
    Page<AsignacionRutina> findByRutina_IdAndEstado(Long rutinaId,String estado,Pageable pageable);
    boolean existsByRutina_IdAndCliente_IdAndEstado(Long rutinaId,Long clienteId,String estado);
    boolean existsByRutina_Id(Long rutinaId);
    // Consultar primero el cliente permite usar el mismo bloqueo que inicia entrenamientos.
    @Query("select a.cliente.id from AsignacionRutina a where a.id = :asignacionId "
         + "and a.rutina.id = :rutinaId and a.entrenador.id = :entrenadorId")
    java.util.Optional<Long> clienteIdAsignacion(@Param("rutinaId") Long rutinaId,
            @Param("asignacionId") Long asignacionId,@Param("entrenadorId") Long entrenadorId);

    @Query("select case when count(s) > 0 then true else false end from Sesion s "
         + "where s.asignacion.id = :asignacionId and s.estado = 'EN_CURSO'")
    boolean tieneSesionEnCurso(@Param("asignacionId") Long asignacionId);

    // Solo programas disponibles para iniciar nuevos entrenamientos.
    // Las asignaciones archivadas siguen existiendo para el historial de sesiones.
    @Query("select a from AsignacionRutina a where a.cliente.id = :clienteId "
         + "and a.estado = 'ACTIVA' and a.rutina.activa = true")
    Page<AsignacionRutina> listarDisponiblesCliente(@Param("clienteId") Long clienteId, Pageable pageable);
    @Query("select a from AsignacionRutina a where a.entrenador.id = :entrenadorId and a.rutina.id = :rutinaId and exists (select r.id from EntrenadorCliente r where r.entrenador.id = :entrenadorId and r.cliente.id = a.cliente.id and r.activo = true)")
    Page<AsignacionRutina> listarVisiblesParaEntrenador(@Param("entrenadorId") Long entrenadorId,
          @Param("rutinaId") Long rutinaId, Pageable pageable);
}
