package com.gymflow.api.repository;
import com.gymflow.api.model.AtencionPremium;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface AtencionPremiumRepository extends JpaRepository<AtencionPremium,Long>{
 Page<AtencionPremium> findByTipoAndEstadoAndFechaGreaterThanAndFechaLessThanEqual(
 String tipo,String estado,OffsetDateTime desde,OffsetDateTime hasta,Pageable pagina);
 List<AtencionPremium> findTop50ByCliente_IdOrderByFechaDesc(Long clienteId);
 List<AtencionPremium> findTop50ByEntrenador_IdAndCliente_IdOrderByFechaDesc(Long entrenadorId,Long clienteId);
 long countByCliente_IdAndTipoAndEstadoNotAndFechaGreaterThanEqualAndFechaLessThan(
   Long clienteId,String tipo,String estado,OffsetDateTime desde,OffsetDateTime hasta);
 boolean existsByEntrenador_IdAndTipoAndEstadoAndFechaBetween(Long entrenadorId,String tipo,String estado,OffsetDateTime desde,OffsetDateTime hasta);
}
