package com.gymflow.api.repository;
import com.gymflow.api.model.CredencialAcceso;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
public interface CredencialAccesoRepository extends JpaRepository<CredencialAcceso,Long>{
    Optional<CredencialAcceso> findByTokenHash(String hash);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CredencialAcceso c where c.id=:id")
    Optional<CredencialAcceso> bloquearPorId(@Param("id") Long id);
    @Modifying
    @Query("delete from CredencialAcceso c where c.expiraEn < :limite")
    int purgarHistoricas(@Param("limite") OffsetDateTime limite);
    @Modifying(clearAutomatically=true,flushAutomatically=true)
    @Query("update CredencialAcceso c set c.revocadaEn=:ahora where c.cliente.id=:clienteId and c.revocadaEn is null and c.utilizadaEn is null")
    int revocarAnteriores(@Param("clienteId") Long clienteId,@Param("ahora") OffsetDateTime ahora);
}
