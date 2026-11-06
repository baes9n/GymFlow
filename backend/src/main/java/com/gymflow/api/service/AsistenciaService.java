package com.gymflow.api.service;

import com.gymflow.api.dto.AsistenciaResponse;
import com.gymflow.api.dto.RegistrarAsistenciaRequest;
import com.gymflow.api.dto.ResumenAsistenciaClienteResponse;
import com.gymflow.api.dto.ResumenAsistenciaDiariaResponse;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.Asistencia;
import com.gymflow.api.model.TerminalAcceso;
import com.gymflow.api.model.Membresia;
import com.gymflow.api.model.Usuario;
import com.gymflow.api.model.enums.EstadoMembresia;
import com.gymflow.api.model.enums.RolUsuario;
import com.gymflow.api.repository.AsistenciaRepository;
import com.gymflow.api.repository.MembresiaRepository;
import com.gymflow.api.repository.UsuarioRepository;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AsistenciaService {
    private final UsuarioRepository usuarios;
    private final MembresiaRepository membresias;
    private final AsistenciaRepository asistencias;
    private final ZoneId zona;

    public AsistenciaService(UsuarioRepository usuarios, MembresiaRepository membresias,
            AsistenciaRepository asistencias,
            @Value("${gymflow.asistencia.zona-horaria:America/Guayaquil}") String zonaHoraria) {
        this.usuarios = usuarios;
        this.membresias = membresias;
        this.asistencias = asistencias;
        this.zona = ZoneId.of(zonaHoraria);
    }

    /**
     * Se bloquea la fila del cliente, igual que durante el checkout.
     * Con dos instancias de API, la misma persona no puede marcar dos veces
     * el mismo dia (ni comprar y registrar simultaneamente con datos obsoletos).
     */
    @Transactional
    public AsistenciaResponse registrar(RegistrarAsistenciaRequest req, Long idAdmin) {
        Usuario cliente = usuarios.bloquearPorId(req.clienteId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
        if (cliente.getRol() != RolUsuario.CLIENTE || !cliente.isActivo()) {
            throw new ApiException(HttpStatus.CONFLICT, "El usuario no es un cliente activo");
        }
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        Membresia membresia = membresias.findByCliente_Id(cliente.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                        "El cliente no tiene una membresia vigente"));
        if (membresia.getEstado() != EstadoMembresia.ACTIVA
                || membresia.getInicioEn().isAfter(ahora)
                || !membresia.getVenceEn().isAfter(ahora)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "La membresia esta vencida, cancelada o aun no ha iniciado");
        }

        LocalDate dia = ahora.atZoneSameInstant(zona).toLocalDate();
        OffsetDateTime inicio = limite(dia);
        OffsetDateTime fin = limite(dia.plusDays(1));
        if (asistencias.existsByCliente_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
                cliente.getId(), inicio, fin)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Ya existe una asistencia para este cliente en el dia actual");
        }

        Usuario admin = usuarios.findById(idAdmin)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Administrador inexistente"));
        Asistencia asistencia = new Asistencia();
        asistencia.setCliente(cliente);
        asistencia.setRegistradoPor(admin);
        asistencia.setOrigen("RECEPCION");
        asistencia.setFechaHora(ahora);
        return AsistenciaResponse.de(asistencias.saveAndFlush(asistencia));
    }

    /** Comparte el mismo bloqueo por cliente y las mismas restricciones del ingreso manual. */
    @Transactional
    public AsistenciaResponse registrarConQr(Usuario cliente, TerminalAcceso terminal) {
        Usuario u = usuarios.bloquearPorId(cliente.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
        if (u.getRol() != RolUsuario.CLIENTE || !u.isActivo())
            throw new ApiException(HttpStatus.CONFLICT, "Cuenta sin acceso");
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        Membresia m = membresias.findByCliente_Id(u.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Membresía no vigente"));
        if (m.getEstado()!=EstadoMembresia.ACTIVA || m.getInicioEn().isAfter(ahora) || !m.getVenceEn().isAfter(ahora))
            throw new ApiException(HttpStatus.CONFLICT, "Membresía vencida o cancelada");
        LocalDate dia=ahora.atZoneSameInstant(zona).toLocalDate();
        if(asistencias.existsByCliente_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(u.getId(), limite(dia), limite(dia.plusDays(1))))
            throw new ApiException(HttpStatus.CONFLICT,"El ingreso de hoy ya está registrado");
        Asistencia a=new Asistencia();a.setCliente(u);a.setOrigen("QR");a.setRegistradoPor(null);a.setTerminal(terminal);a.setFechaHora(ahora);
        return AsistenciaResponse.de(asistencias.saveAndFlush(a));
    }

    @Transactional(readOnly = true)
    public Page<AsistenciaResponse> listarAdmin(Long clienteId, LocalDate desde, LocalDate hasta,
            int pagina, int tamano) {
        var pageable = pagina(pagina, tamano);
        if (clienteId != null && clienteId <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "clienteId debe ser positivo");
        }
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La fecha hasta no puede ser anterior a desde");
        }
        Specification<Asistencia> filtro = (root, query, cb) -> cb.conjunction();
        if (clienteId != null) {
            filtro = filtro.and((root, query, cb) -> cb.equal(root.get("cliente").get("id"), clienteId));
        }
        if (desde != null) {
            OffsetDateTime inicio = limite(desde);
            filtro = filtro.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaHora"), inicio));
        }
        if (hasta != null) {
            OffsetDateTime fin = limite(hasta.plusDays(1));
            filtro = filtro.and((root, query, cb) -> cb.lessThan(root.get("fechaHora"), fin));
        }
        return asistencias.findAll(filtro, pageable).map(AsistenciaResponse::de);
    }

    @Transactional(readOnly = true)
    public Page<AsistenciaResponse> listarCliente(Long idCliente, int pagina, int tamano) {
        return asistencias.findByCliente_Id(idCliente, pagina(pagina, tamano))
                .map(AsistenciaResponse::de);
    }

    @Transactional(readOnly = true)
    public ResumenAsistenciaClienteResponse resumenCliente(Long idCliente) {
        LocalDate hoy = LocalDate.now(zona);
        OffsetDateTime mesInicio = limite(hoy.withDayOfMonth(1));
        OffsetDateTime mesFin = limite(hoy.withDayOfMonth(1).plusMonths(1));
        return new ResumenAsistenciaClienteResponse(
                asistencias.countByCliente_Id(idCliente),
                asistencias.countByCliente_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
                        idCliente, mesInicio, mesFin),
                asistencias.findFirstByCliente_IdOrderByFechaHoraDesc(idCliente)
                        .map(Asistencia::getFechaHora).orElse(null), zona.getId());
    }

    @Transactional(readOnly = true)
    public ResumenAsistenciaDiariaResponse resumenDiario(LocalDate fecha) {
        LocalDate dia = fecha == null ? LocalDate.now(zona) : fecha;
        long registros = asistencias.countByFechaHoraGreaterThanEqualAndFechaHoraLessThan(
                limite(dia), limite(dia.plusDays(1)));
        return new ResumenAsistenciaDiariaResponse(dia, registros, zona.getId());
    }

    private OffsetDateTime limite(LocalDate dia) {
        return dia.atStartOfDay(zona).withZoneSameInstant(ZoneOffset.UTC).toOffsetDateTime();
    }

    private static PageRequest pagina(int numero, int tamano) {
        if (numero < 0 || tamano < 1 || tamano > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La pagina debe ser >= 0 y el tamano debe estar entre 1 y 50");
        }
        return PageRequest.of(numero, tamano,
                Sort.by(Sort.Order.desc("fechaHora"), Sort.Order.desc("id")));
    }
}
