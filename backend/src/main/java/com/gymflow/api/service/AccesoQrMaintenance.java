package com.gymflow.api.service;
import com.gymflow.api.repository.CredencialAccesoRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/** Depuración de credenciales QR caducadas: el historial de asistencias no se modifica. */
@Service
public class AccesoQrMaintenance {
    private final CredencialAccesoRepository repo;
    public AccesoQrMaintenance(CredencialAccesoRepository repo){this.repo=repo;}
    @Scheduled(cron="0 0 */6 * * *", zone="UTC")
    @Transactional
    public void eliminarTokensAntiguos(){repo.purgarHistoricas(OffsetDateTime.now(ZoneOffset.UTC).minusDays(2));}
}
