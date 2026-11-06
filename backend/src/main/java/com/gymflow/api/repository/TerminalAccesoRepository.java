package com.gymflow.api.repository;
import com.gymflow.api.model.TerminalAcceso;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TerminalAccesoRepository extends JpaRepository<TerminalAcceso,Long>{
    Optional<TerminalAcceso> findBySecretoHash(String hash);
}
