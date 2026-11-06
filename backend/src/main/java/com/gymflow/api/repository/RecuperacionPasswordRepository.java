package com.gymflow.api.repository;

import com.gymflow.api.model.RecuperacionPassword;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecuperacionPasswordRepository extends JpaRepository<RecuperacionPassword, Long> {
    Optional<RecuperacionPassword> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RecuperacionPassword r where r.usuarioId = :usuarioId")
    Optional<RecuperacionPassword> bloquearPorUsuarioId(@Param("usuarioId") Long usuarioId);
}
