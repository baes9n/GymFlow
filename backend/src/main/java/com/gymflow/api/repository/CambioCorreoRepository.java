package com.gymflow.api.repository;
import com.gymflow.api.model.CambioCorreo;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
public interface CambioCorreoRepository extends JpaRepository<CambioCorreo,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select c from CambioCorreo c where c.tokenHash=:tokenHash")
 Optional<CambioCorreo> findByTokenHashLocked(String tokenHash);
}
