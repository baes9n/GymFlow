package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.model.enums.*;
import com.gymflow.api.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PagoService {
    private final PagoRepository pagos;
    private final PlanRepository planes;
    private final MembresiaRepository membresias;
    private final UsuarioRepository usuarios;
    private final ConfiguracionNegocioRepository negocio;
    private final CotizadorCambioService cotizador;
    private NotificacionService notificaciones;
    @org.springframework.beans.factory.annotation.Autowired
    public void notificaciones(NotificacionService n){this.notificaciones=n;}


    public PagoService(PagoRepository pagos, PlanRepository planes,
                       MembresiaRepository membresias, UsuarioRepository usuarios,
                       ConfiguracionNegocioRepository negocio, CotizadorCambioService cotizador) {
        this.cotizador=cotizador;
        this.pagos = pagos; this.planes = planes; this.membresias = membresias; this.usuarios = usuarios;
        this.negocio = negocio;
    }

    // Compatibilidad con la API y las pruebas de las etapas anteriores.
    @Transactional
    public ResultadoCheckout procesar(Long clienteId, PagoSimuladoRequest req) {
        return realizar(clienteId, req.planId(), req.escenario(), req.claveIdempotencia(), req.periodoMeses(),
            MetodoPago.SIMULADOR_LEGACY, null, null, null, null, true, req.modalidadCambio(), req.importeEsperadoUsd());
    }

    // Solo tarjetas de prueba predefinidas. No se persisten PAN, CVV ni fecha de vencimiento.
    @Transactional
    public ResultadoCheckout procesarTarjeta(Long clienteId, PagoTarjetaPruebaRequest req) {
        if (!Set.of("4242424242424242", "4000000000000002").contains(req.numeroPrueba()))
            throw new ApiException(HttpStatus.BAD_REQUEST,
                "Solo se admiten tarjetas de prueba indicadas por GymFlow; nunca ingreses una tarjeta real");
        if (req.titular().isBlank() || !req.titular().strip().matches("[\\p{L} .'-]{3,90}"))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Titular de prueba invalido");
        YearMonth expiracion = YearMonth.of(req.vencimientoAnio(), req.vencimientoMes());
        if (expiracion.isBefore(YearMonth.now(ZoneOffset.UTC)))
            throw new ApiException(HttpStatus.BAD_REQUEST, "La tarjeta de prueba esta vencida");
        if (!"123".equals(req.cvvPrueba()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Codigo de prueba invalido: usa 123");
        EscenarioPago resultado = req.numeroPrueba().equals("4242424242424242")
            ? EscenarioPago.APROBAR : EscenarioPago.RECHAZAR;
        return realizar(clienteId, req.planId(), resultado, req.claveIdempotencia(), req.periodoMeses(),
            MetodoPago.TARJETA_PRUEBA, req.numeroPrueba().substring(12), null, null, null, true, req.modalidadCambio(), req.importeEsperadoUsd());
    }

    // Solo ADMIN, atestiguando que recibio dinero en caja fisica.
    @Transactional
    public ResultadoCheckout cobrarEfectivo(Long cajeroId, PagoEfectivoRequest req) {
        Usuario cajero = usuarios.findById(cajeroId).filter(Usuario::isActivo)
            .filter(u -> u.getRol() == RolUsuario.ADMIN)
            .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "No autorizado para cobrar"));
        return realizar(req.clienteId(), req.planId(), EscenarioPago.APROBAR,
            req.claveIdempotencia(), req.periodoMeses(), MetodoPago.EFECTIVO, null, cajero,
            req.recibidoUsd(), req.observacion(), req.modoPrueba(), req.modalidadCambio(), req.importeEsperadoUsd());
    }

    // Idempotencia y cambios de membresia en una misma transaccion con bloqueo del cliente.
    private ResultadoCheckout realizar(Long clienteId, Long planId, EscenarioPago escenario,
        String clave, Integer periodoMeses, MetodoPago metodo, String ultimos4, Usuario cajero,
        BigDecimal recibido, String observacion, boolean modoPrueba, ModalidadCambio modalidad,
        BigDecimal importeEsperado) {
        Usuario cliente = usuarios.bloquearPorId(clienteId)
            .filter(Usuario::isActivo).filter(u -> u.getRol() == RolUsuario.CLIENTE)
            .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Cliente no disponible"));

        int meses = periodoMeses == null ? 1 : periodoMeses;
        Optional<Pago> anterior = pagos.findByIdempotenciaClave(clave);
        if (anterior.isPresent()) {
            Pago previo = anterior.get();
            if (previo.getPeriodoMeses() != meses
                || !previo.getCliente().getId().equals(clienteId)
                || !previo.getPlan().getId().equals(planId)
                || previo.getEscenario() != escenario
                || previo.getMetodoPago() != metodo
                || !Objects.equals(previo.getTarjetaUltimos4(), ultimos4)
                || !Objects.equals(previo.getCajero() == null ? null : previo.getCajero().getId(),
                      cajero == null ? null : cajero.getId())
                || !equalAmount(previo.getRecibidoUsd(), recibido)
                || !Objects.equals(previo.getEntorno(), metodo==MetodoPago.EFECTIVO&&!modoPrueba?"REGISTRADO":"SIMULADO")
                || (previo.getTipoOperacion()!=null && previo.getModalidadCambio()!=(modalidad==null
                    ? ("MEJORA".equals(previo.getTipoOperacion())?ModalidadCambio.SOLO_RESTANTE:ModalidadCambio.EXTENDER)
                    : modalidad)))
                throw new ApiException(HttpStatus.CONFLICT,
                    "Esta clave de idempotencia ya se uso en otra operacion");
            return resultado(true, previo);
        }

        // El cobro comercial exige datos para el comprobante. El endpoint legado
        // de pruebas se conserva para compatibilidad con tests anteriores.
        if (escenario == EscenarioPago.APROBAR && metodo != MetodoPago.SIMULADOR_LEGACY &&
            (cliente.getTipoDocumento()==null || cliente.getNumeroDocumento()==null ||
             cliente.getProvincia()==null || cliente.getCiudad()==null || cliente.getDireccion()==null)) {
            throw new ApiException(HttpStatus.CONFLICT,
                "Completa los datos de facturación antes de realizar el pago");
        }
        Plan plan = planes.findById(planId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Plan no encontrado"));
        if (!plan.isActivo())
            throw new ApiException(HttpStatus.CONFLICT, "El plan no esta disponible");
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        Membresia actual = membresias.findByCliente_Id(clienteId).orElse(null);
        boolean vigente = CotizadorCambioService.vigente(actual, ahora);
        var calculo=cotizador.calcular(actual,plan,meses,modalidad,ahora);
        var cotizacion=calculo.quote();
        if (importeEsperado!=null && cotizacion.totalUsd().compareTo(importeEsperado)!=0)
            throw new ApiException(HttpStatus.CONFLICT,
              "La cotización cambió. Actualiza el importe y confírmalo antes de pagar.");
        if (metodo == MetodoPago.EFECTIVO &&
            (recibido == null || recibido.compareTo(cotizacion.totalUsd()) < 0))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Efectivo insuficiente para la cotización calculada");

        Pago pago = new Pago();
        pago.setCliente(cliente); pago.setPlan(plan); pago.setPlanNombreSnapshot(plan.getNombre()); pago.setImporteUsd(cotizacion.totalUsd());
        pago.setPeriodoMeses(cotizacion.mesesAdicionales()); pago.setDiasContratados(cotizacion.diasAdicionales());
        pago.setTipoOperacion(cotizacion.tipoOperacion());
        pago.setModalidadCambio(cotizacion.modalidadCambio());
        pago.setCreditoAplicadoUsd(cotizacion.creditoAnteriorUsd());
        pago.setCostoMejoraUsd(cotizacion.diferenciaMejoraUsd());
        pago.setCostoExtensionUsd(cotizacion.periodoAdicionalUsd());
        pago.setVenceAntes(cotizacion.venceAntes());pago.setVenceDespues(cotizacion.venceDespues());
        pago.setNivelSnapshot(plan.getNivel()==NivelMembresia.LEGACY?NivelMembresia.PLUS:plan.getNivel());
        pago.setIdempotenciaClave(clave);
        pago.setReferencia("GF-" + UUID.randomUUID().toString().replace("-", "").toUpperCase());
        pago.setEscenario(escenario); pago.setCreadoEn(ahora); pago.setProcesadoEn(ahora);
        pago.setMetodoPago(metodo); pago.setEntorno(metodo==MetodoPago.EFECTIVO&&!modoPrueba?"REGISTRADO":"SIMULADO");
        pago.setTarjetaUltimos4(ultimos4);
        pago.setCajero(cajero); pago.setRecibidoUsd(recibido);
        pago.setCambioUsd(recibido == null ? null : recibido.subtract(cotizacion.totalUsd()));
        pago.setObservacion(observacion == null ? null : observacion.strip());
        // Datos historicos inmutables, capturados dentro de la transaccion.
        pago.setCompradorNombre(cliente.getNombre()+" "+cliente.getApellido());
        pago.setCompradorDocumento(cliente.getNumeroDocumento());
        pago.setCompradorCiudad(cliente.getCiudad());
        pago.setCompradorDireccion(cliente.getDireccion());
        pago.setConceptoSnapshot("MEJORA".equals(cotizacion.tipoOperacion())
            ? "Mejora a "+plan.getNombre()+" · "+(cotizacion.diasAdicionales()==0?"conserva vencimiento":"extiende "+cotizacion.diasAdicionales()+" dias")
            : "Membresia "+plan.getNombre()+" · "+cotizacion.diasAdicionales()+" dias");
        ConfiguracionNegocio negocioActual = negocio.findById(1L).orElseThrow();
        pago.setEmisorNombre(negocioActual.getNombreComercial());
        pago.setEmisorRazonSocial(negocioActual.getRazonSocial());
        pago.setEmisorRuc(negocioActual.getRuc());
        pago.setEmisorDireccion(negocioActual.getDireccion());
        pago.setEmisorCiudad(negocioActual.getCiudad());
        pago.setEmisorTelefono(negocioActual.getTelefono());
        pago.setEmisorCorreo(negocioActual.getCorreo());

        if (escenario == EscenarioPago.RECHAZAR) {
            pago.setEstado(EstadoPago.RECHAZADO);
        } else {
            pago.setEstado(EstadoPago.APROBADO);
            if (actual == null) {
                actual = new Membresia(); actual.setCliente(cliente); actual.setInicioEn(ahora);
            } else if (!vigente) {
                cotizador.limpiarSiVencida(actual,ahora);
                actual.setInicioEn(ahora);
            }
            // Antes de cambiar el plan, conservar cobertura anterior de contratos V16.
            if (vigente && "RENOVACION".equals(cotizacion.tipoOperacion()))
                cotizador.asegurarCreditoPrevio(actual,ahora);
            actual.setPlan(plan); actual.setEstado(EstadoMembresia.ACTIVA);
            actual.setNivelContratado(plan.getNivel()==NivelMembresia.LEGACY?NivelMembresia.PLUS:plan.getNivel());
            actual.setVenceEn(cotizacion.venceDespues());
            actual = membresias.saveAndFlush(actual);
            cotizador.aplicar(actual,plan,cotizacion,calculo.restantes(),ahora);
            pago.setMembresia(actual);
        }
        Pago guardado=pagos.saveAndFlush(pago);
        if(notificaciones!=null){
            boolean aprobado=guardado.getEstado()==EstadoPago.APROBADO;
            notificaciones.emitir(clienteId,"PAGOS",aprobado?"Pago registrado · "+guardado.getReferencia():"Pago no aprobado",
              aprobado?"Comprobante "+guardado.getReferencia()+" · "+guardado.getPlanNombreSnapshot()+" · USD "+guardado.getImporteUsd().toPlainString()+" · "+(guardado.getMetodoPago()==MetodoPago.EFECTIVO?"efectivo en caja":guardado.getMetodoPago()==MetodoPago.TARJETA_PRUEBA?"tarjeta de prueba":"simulación")+". Consulta tu comprobante adjunto en el correo.":"La operación "+guardado.getReferencia()+" no fue aprobada. No se registró un cobro.",
              "/sistema/planes?pago="+guardado.getId(),(aprobado?"comprobante-pago:":"pago-rechazado:")+guardado.getId());
        }
        return resultado(false, guardado);
    }

    private static boolean equalAmount(BigDecimal a, BigDecimal b) {
        return a == null ? b == null : b != null && a.compareTo(b) == 0;
    }
    private static ResultadoCheckout resultado(boolean reutilizada, Pago pago) {
        MembresiaResponse m = pago.getMembresia() == null ? null
            : MembresiaResponse.de(pago.getMembresia(), OffsetDateTime.now(ZoneOffset.UTC));
        return new ResultadoCheckout(reutilizada, PagoResponse.de(pago), m);
    }

    @Transactional(readOnly = true)
    public ResumenCajaResponse resumenCaja() {
        ZoneId zona = ZoneId.of("America/Guayaquil");
        LocalDate hoy = LocalDate.now(zona);
        OffsetDateTime desde = hoy.atStartOfDay(zona).toOffsetDateTime();
        OffsetDateTime hasta = hoy.plusDays(1).atStartOfDay(zona).toOffsetDateTime();
        long efectivo = 0, tarjeta = 0, todos = 0;
        BigDecimal totalEfectivo = BigDecimal.ZERO, totalTarjeta = BigDecimal.ZERO;
        for (Pago p : pagos.findByProcesadoEnGreaterThanEqualAndProcesadoEnLessThan(desde, hasta)) {
            if (p.getEstado() != EstadoPago.APROBADO) continue;
            todos++;
            if (p.getMetodoPago() == MetodoPago.EFECTIVO && "REGISTRADO".equals(p.getEntorno())) {
                efectivo++; totalEfectivo = totalEfectivo.add(p.getImporteUsd());
            } else if (p.getMetodoPago() == MetodoPago.TARJETA_PRUEBA) {
                tarjeta++; totalTarjeta = totalTarjeta.add(p.getImporteUsd());
            }
        }
        // Nunca reportar simulaciones como dinero real de la caja.
        return new ResumenCajaResponse(hoy, todos, efectivo, tarjeta,
            totalEfectivo, totalTarjeta, totalEfectivo);
    }

    @Transactional(readOnly = true)
    public Page<PagoResponse> propios(Long id, int pagina, int tamano) {
        return pagos.findByCliente_Id(id, PlanService.paginacion(pagina, tamano)).map(PagoResponse::de);
    }
    @Transactional(readOnly = true)
    public Page<PagoResponse> todos(Long clienteId, int pagina, int tamano) {
        var pageable = PlanService.paginacion(pagina, tamano);
        return (clienteId == null ? pagos.findAll(pageable) : pagos.findByCliente_Id(clienteId, pageable))
            .map(PagoResponse::de);
    }
    @Transactional(readOnly = true)
    public PagoResponse propio(Long clienteId, Long id) { return PagoResponse.de(cargarPropio(clienteId, id)); }
    @Transactional(readOnly = true)
    public PagoResponse administrativo(Long id) {
        return PagoResponse.de(pagos.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Pago no encontrado")));
    }
    @Transactional(readOnly = true)
    public ComprobanteDemoResponse comprobante(Long clienteId, Long id) {
        return recibo(cargarPropio(clienteId, id));
    }
    @Transactional(readOnly = true)
    public ComprobanteDemoResponse comprobanteAdmin(Long id) {
        return recibo(pagos.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Pago no encontrado")));
    }
    private ComprobanteDemoResponse recibo(Pago pago) {
        if (pago.getEstado() != EstadoPago.APROBADO)
            throw new ApiException(HttpStatus.CONFLICT, "Los pagos rechazados no tienen comprobante");
        String leyenda = pago.getMetodoPago() == MetodoPago.EFECTIVO
            ? ("REGISTRADO".equals(pago.getEntorno()) ? "EFECTIVO DECLARADO RECIBIDO EN CAJA - NO EQUIVALE A FACTURA ELECTRONICA" : "EFECTIVO SIMULADO - NO SE HA RECIBIDO DINERO REAL")
            : (pago.getMetodoPago() == MetodoPago.TARJETA_PRUEBA ? "PAGO CON TARJETA DE PRUEBA - SIN CARGO BANCARIO REAL" : "SIMULACION LEGACY - SIN COBRO REAL");
        return new ComprobanteDemoResponse("CONSTANCIA_GYMFLOW", leyenda,
            pago.getReferencia(), pago.getId(), pago.getCliente().getId(),
            pago.getPlan().getId(), pago.getPlanNombreSnapshot()==null?pago.getPlan().getNombre():pago.getPlanNombreSnapshot(), pago.getImporteUsd(),
            "USD", pago.getEstado().name(), pago.getProcesadoEn(),
            pago.getMetodoPago().name(), pago.getTarjetaUltimos4(),
            pago.getCajero() == null ? null : pago.getCajero().getId(),
            pago.getRecibidoUsd(), pago.getCambioUsd(),
            pago.getCompradorNombre()==null ? pago.getCliente().getNombre()+" "+pago.getCliente().getApellido():pago.getCompradorNombre(),
            pago.getCompradorNombre()==null ? pago.getCliente().getNumeroDocumento():pago.getCompradorDocumento(),
            pago.getCompradorNombre()==null ? pago.getCliente().getDireccion():pago.getCompradorDireccion(),
            pago.getCompradorNombre()==null ? pago.getCliente().getCiudad():pago.getCompradorCiudad(),
            pago.getEmisorNombre()==null ? negocio.findById(1L).orElseThrow().getNombreComercial():pago.getEmisorNombre(),
            pago.getEmisorRazonSocial(),pago.getEmisorRuc(),pago.getEmisorDireccion(),
            pago.getEmisorCiudad(),pago.getEmisorTelefono(),pago.getEmisorCorreo(),
            pago.getConceptoSnapshot()==null ? "Membresia " + pago.getPlan().getNombre() : pago.getConceptoSnapshot(),
            pago.getCompradorNombre()!=null, pago.getCajero()==null?null:pago.getCajero().getNombre()+" "+pago.getCajero().getApellido());
    }
    private Pago cargarPropio(Long clienteId, Long id) {
        return pagos.findByIdAndCliente_Id(id, clienteId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Pago no encontrado"));
    }
}
