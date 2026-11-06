package com.gymflow.api.repository;
import com.gymflow.api.model.FotoPerfil;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface FotoPerfilRepository extends JpaRepository<FotoPerfil,Long> {
 Optional<FotoPerfil> findByToken(String token);
}
