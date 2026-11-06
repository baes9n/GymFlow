package com.gymflow.api.repository;
import com.gymflow.api.model.VerificacionCorreo;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface VerificacionCorreoRepository extends JpaRepository<VerificacionCorreo,Long>{
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select v from VerificacionCorreo v where v.tokenHash = :hash")
 Optional<VerificacionCorreo> buscarPorTokenBloqueado(@Param("hash") String hash);
}
