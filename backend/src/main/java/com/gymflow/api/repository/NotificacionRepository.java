package com.gymflow.api.repository;

import com.gymflow.api.model.Notificacion;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface NotificacionRepository extends JpaRepository<Notificacion,Long> {
 Page<Notificacion> findByUsuario_IdAndOcultaEnIsNull(Long usuarioId,Pageable pagina);
 Page<Notificacion> findByUsuario_IdAndLeidaEnIsNullAndOcultaEnIsNull(Long usuarioId,Pageable pagina);
 Page<Notificacion> findByUsuario_IdAndTipoAndOcultaEnIsNull(Long usuarioId,String tipo,Pageable pagina);
 Page<Notificacion> findByUsuario_IdAndTipoAndLeidaEnIsNullAndOcultaEnIsNull(Long usuarioId,String tipo,Pageable pagina);
 Optional<Notificacion> findByIdAndUsuario_IdAndOcultaEnIsNull(Long id,Long usuarioId);
 long countByUsuario_IdAndLeidaEnIsNullAndOcultaEnIsNull(Long usuarioId);
 boolean existsByUsuario_IdAndClaveEvento(Long usuarioId,String claveEvento);
 @Query("select n from Notificacion n join fetch n.usuario where n.id=:id")
 Optional<Notificacion> findConUsuario(@Param("id") Long id);
 @Modifying @Transactional
 @Query("update Notificacion n set n.leidaEn = :ahora where n.usuario.id = :usuarioId and n.leidaEn is null and n.ocultaEn is null")
 int marcarTodas(@Param("usuarioId") Long usuarioId,@Param("ahora") OffsetDateTime ahora);
 @Query("select n.id from Notificacion n where n.emailEstado in ('PENDIENTE','REINTENTO','ENVIANDO') and n.emailProximoIntento <= :ahora order by n.emailProximoIntento,n.id")
 Page<Long> pendientes(@Param("ahora") OffsetDateTime ahora,Pageable pagina);
 @Modifying @Transactional
 @Query("update Notificacion n set n.emailEstado='ENVIANDO',n.emailProximoIntento=:vence where n.id=:id and n.emailEstado in ('PENDIENTE','REINTENTO','ENVIANDO') and n.emailProximoIntento<=:ahora")
 int reclamar(@Param("id") Long id,@Param("ahora") OffsetDateTime ahora,@Param("vence") OffsetDateTime vence);
}
