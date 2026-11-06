package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.model.enums.RolUsuario;
import com.gymflow.api.repository.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeguimientoService {
    private final UsuarioRepository usuarios;
    private final BeneficiosService beneficios;
    private final AsignacionRutinaRepository asignaciones;
    private final EntrenadorClienteRepository relaciones;
    private final RutinaEjercicioRepository detalles;
    private final SesionRepository sesiones;
    private final SerieRealizadaRepository series;
    private final MedidaCorporalRepository medidas;
    private final AsistenciaRepository asistencias;
    private final SesionExcepcionRepository excepciones;
    // QR reciente, y no cualquier asistencia de hace horas: tiempo de estancia estimado.
    private static final java.time.Duration VENTANA_GIMNASIO=java.time.Duration.ofHours(3);

    public SeguimientoService(UsuarioRepository usuarios,
            AsignacionRutinaRepository asignaciones,EntrenadorClienteRepository relaciones,
            RutinaEjercicioRepository detalles,SesionRepository sesiones,
            SerieRealizadaRepository series,MedidaCorporalRepository medidas, BeneficiosService beneficios,
            AsistenciaRepository asistencias,SesionExcepcionRepository excepciones){
        this.usuarios=usuarios;this.asignaciones=asignaciones;
        this.relaciones=relaciones;this.detalles=detalles;this.sesiones=sesiones;
        this.series=series;this.medidas=medidas;this.beneficios=beneficios;
        this.asistencias=asistencias;this.excepciones=excepciones;
    }

    private static OffsetDateTime ahora(){return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);}
    private static Pageable pagina(int numero,int tamano){return PageRequest.of(numero,tamano,Sort.by(Sort.Direction.DESC,"id"));}
    private Usuario cliente(Long clienteId){
        Usuario u=usuarios.findById(clienteId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cliente no encontrado"));
        if(u.getRol()!=RolUsuario.CLIENTE || !u.isActivo())
            throw new ApiException(HttpStatus.CONFLICT,"El cliente no esta activo");
        return u;
    }
    @Transactional(readOnly=true)
    public AccesoEntrenamientoResponse estadoAcceso(Long clienteId){
        var registro=asistencias.findFirstByCliente_IdAndOrigenOrderByFechaHoraDesc(clienteId,"QR");
        OffsetDateTime ahora=ahora();
        if(registro.isEmpty())return new AccesoEntrenamientoResponse(false,null,null,
            "Escanea tu QR en la entrada del gimnasio para habilitar el entrenamiento.");
        OffsetDateTime ingreso=registro.get().getFechaHora();
        OffsetDateTime limite=ingreso.plus(VENTANA_GIMNASIO);
        boolean habilitado=!ingreso.isAfter(ahora) && limite.isAfter(ahora);
        return new AccesoEntrenamientoResponse(habilitado,ingreso,limite,
            habilitado?"Ingreso confirmado. Puedes comenzar tu rutina.":
            "Tu último ingreso QR ya no está vigente para iniciar entrenamientos.");
    }
    private void exigirAccesoPresencial(Long clienteId){
        if(!estadoAcceso(clienteId).permitido())
            throw new ApiException(HttpStatus.FORBIDDEN,"Debes registrar un ingreso QR reciente al gimnasio para comenzar.");
    }
    private void comprobarMembresia(Long id){
        beneficios.requiereEntrenador(id);
    }
    private void autorizacionEntrenador(Long entrenadorId,Long clienteId){
        if(clienteId==null || clienteId<=0) throw new ApiException(HttpStatus.BAD_REQUEST,"Cliente invalido");
        if(!relaciones.existsByEntrenador_IdAndCliente_IdAndActivoTrue(entrenadorId,clienteId))
             throw new ApiException(HttpStatus.FORBIDDEN,"Cliente no asignado a este entrenador");
    }
    private Sesion sesionPropia(Long id,Long clienteId){
        if(id==null || id<=0) throw new ApiException(HttpStatus.BAD_REQUEST,"Sesion invalida");
        return sesiones.findByIdAndCliente_Id(id,clienteId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Sesion no encontrada"));
    }

    // Bloqueo pesimista sobre la fila del cliente: evita que dos servidores creen
    // sesiones EN_CURSO simultaneas para el mismo usuario.
    @Transactional
    public SesionResponse iniciar(Long clienteId,IniciarSesionRequest req){
        Usuario u=usuarios.bloquearPorId(clienteId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cliente no encontrado"));
        if(u.getRol()!=RolUsuario.CLIENTE || !u.isActivo())
            throw new ApiException(HttpStatus.CONFLICT,"Cliente inactivo");
        // Comprobar primero que la asignacion pertenece al cliente autenticado.
        // Las asignaciones ajenas deben responder 404, incluso sin membresia.
        AsignacionRutina a=asignaciones.findById(req.asignacionRutinaId())
            .filter(v->v.getCliente().getId().equals(clienteId))
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Asignacion no encontrada"));
        if(!"ACTIVA".equals(a.getEstado()) || !a.getRutina().isActiva())
            throw new ApiException(HttpStatus.CONFLICT,"Rutina o asignacion inactiva");
        if(!relaciones.existsByEntrenador_IdAndCliente_IdAndActivoTrue(a.getEntrenador().getId(),clienteId))
            throw new ApiException(HttpStatus.FORBIDDEN,"La relacion con el entrenador ya no esta activa");
        // Solo despues de comprobar la propiedad de la asignacion se verifica la membresia.
        comprobarMembresia(clienteId);
        exigirAccesoPresencial(clienteId);
        if(sesiones.existsByCliente_IdAndEstado(clienteId,"EN_CURSO"))
            throw new ApiException(HttpStatus.CONFLICT,"Primero finaliza o cancela la sesion anterior");
        Sesion s=new Sesion();s.setCliente(u);s.setAsignacion(a);s.setIniciadaEn(ahora());
        return SesionResponse.de(sesiones.saveAndFlush(s));
    }

    @Transactional
    public SerieRealizadaResponse agregarSerie(Long clienteId,Long sesionId,SerieRealizadaRequest req){
        // Compartir el bloqueo del cliente con iniciar/finalizar asegura consistencia.
        usuarios.bloquearPorId(clienteId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cliente no encontrado"));
        Sesion s=sesionPropia(sesionId,clienteId);
        if(!"EN_CURSO".equals(s.getEstado()))
            throw new ApiException(HttpStatus.CONFLICT,"La sesion no admite mas series");
        RutinaEjercicio r=detalles.findById(req.rutinaEjercicioId())
             .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Ejercicio de rutina no encontrado"));
        if(!r.getRutina().getId().equals(s.getAsignacion().getRutina().getId()))
            throw new ApiException(HttpStatus.BAD_REQUEST,"El ejercicio no corresponde a esta rutina");
        if(req.numeroSerie()>r.getSeriesObjetivo())
            throw new ApiException(HttpStatus.BAD_REQUEST,"La serie supera el objetivo de la rutina");
        if(series.existsBySesion_IdAndRutinaEjercicio_IdAndNumeroSerie(sesionId,r.getId(),req.numeroSerie()))
            throw new ApiException(HttpStatus.CONFLICT,"Serie duplicada");
        SerieRealizada sr=new SerieRealizada();sr.setSesion(s);sr.setRutinaEjercicio(r);
        sr.setNumeroSerie(req.numeroSerie());sr.setRepeticiones(req.repeticiones());
        sr.setCargaKg(req.cargaKg());
        SerieRealizada guardada=series.saveAndFlush(sr);
        s.getSeries().add(guardada);
        return SerieRealizadaResponse.de(guardada);
    }

    /**
     * Cierre simplificado: un único comando confirma lo realizado según la
     * prescripción del entrenador. La selección de excepciones es opcional.
     * Todo se persiste en UNA transacción; no hay N peticiones desde el móvil.
     */
    @Transactional
    public SesionResponse finalizarSegunPlan(Long clienteId,Long sesionId,FinalizarPlanRequest req){
        // Bloqueo compartido con inicio / registro manual / cierre.
        usuarios.bloquearPorId(clienteId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cliente no encontrado"));
        Sesion s=sesionPropia(sesionId,clienteId);
        if(!"EN_CURSO".equals(s.getEstado()))
            throw new ApiException(HttpStatus.CONFLICT,"Esta sesion ya fue cerrada");
        if(!s.getSeries().isEmpty())
            throw new ApiException(HttpStatus.CONFLICT,"Esta sesion ya tiene series registradas. Utiliza el cierre normal");
        if(req==null || !Boolean.TRUE.equals(req.confirmaRealizacion()) || req.ejerciciosOmitidosIds()==null)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Confirma los ejercicios realizados");

        List<RutinaEjercicio> plan=detalles.findByRutina_IdOrderByOrdenAsc(s.getAsignacion().getRutina().getId());
        if(plan.isEmpty())
            throw new ApiException(HttpStatus.CONFLICT,"La rutina no tiene ejercicios");
        if(req.ejerciciosOmitidosIds().size()>30)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Demasiados ejercicios omitidos");
        Set<Long> idsValidos=new HashSet<>();
        for(RutinaEjercicio e:plan)idsValidos.add(e.getId());
        Set<Long> omitidos=new HashSet<>(req.ejerciciosOmitidosIds());
        if(omitidos.size()!=req.ejerciciosOmitidosIds().size() || !idsValidos.containsAll(omitidos))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Hay ejercicios omitidos que no corresponden a la rutina");
        // Las observaciones solo pueden referirse a ejercicios marcados como excepcion.
        java.util.Map<Long,String> notasExcepcion=new java.util.HashMap<>();
        if(req.observacionesEjercicios()!=null) for(var obs:req.observacionesEjercicios()){
            if(obs==null || obs.rutinaEjercicioId()==null || obs.nota()==null || obs.nota().isBlank()
                || obs.nota().strip().length()<5 || obs.nota().strip().length()>500
                || !omitidos.contains(obs.rutinaEjercicioId())
                || notasExcepcion.putIfAbsent(obs.rutinaEjercicioId(),obs.nota().strip())!=null)
                throw new ApiException(HttpStatus.BAD_REQUEST,"Observaciones de ejercicios invalidas");
        }
        if(omitidos.size()==plan.size())
            throw new ApiException(HttpStatus.BAD_REQUEST,"No hay ejercicios realizados. Cancela la sesion si no entrenaste");

        List<SerieRealizada> nuevas=new ArrayList<>();
        for(RutinaEjercicio e:plan){
            if(omitidos.contains(e.getId()))continue;
            for(int n=1;n<=e.getSeriesObjetivo();n++){
                SerieRealizada sr=new SerieRealizada();
                sr.setSesion(s);sr.setRutinaEjercicio(e);sr.setNumeroSerie(n);
                sr.setRepeticiones(e.getRepsObjetivo());
                sr.setCargaKg(e.getCargaObjetivoKg()==null?BigDecimal.ZERO:e.getCargaObjetivoKg());
                nuevas.add(sr);
            }
        }
        List<SerieRealizada> guardadas=series.saveAllAndFlush(nuevas);
        s.getSeries().addAll(guardadas);
        // Registrar el motivo individual de cada ejercicio no realizado segun el plan.
        List<SesionExcepcion> excepcionesNuevas=new ArrayList<>();
        for(RutinaEjercicio e:plan) if(omitidos.contains(e.getId())){
            SesionExcepcion ex=new SesionExcepcion();ex.setSesion(s);ex.setRutinaEjercicio(e);
            ex.setNota(notasExcepcion.getOrDefault(e.getId(),"No realizado segun el plan (sin detalle adicional)"));
            excepcionesNuevas.add(ex);
        }
        if(!excepcionesNuevas.isEmpty())excepciones.saveAll(excepcionesNuevas);
        s.setModoRegistro("PLAN_CONFIRMADO");
        s.setNotas(omitidos.isEmpty()?"Realizado segun lo indicado por el entrenador"
            :"Realizado segun plan, con " + omitidos.size() + " ejercicio(s) omitido(s)");
        s.setFinalizadaEn(ahora());
        s.setEstado("COMPLETADA");
        return SesionResponse.de(sesiones.saveAndFlush(s));
    }

    @Transactional
    public SesionResponse finalizar(Long clienteId,Long sesionId,FinalizarSesionRequest req){
        usuarios.bloquearPorId(clienteId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cliente no encontrado"));
        Sesion s=sesionPropia(sesionId,clienteId);
        if(!"EN_CURSO".equals(s.getEstado()))throw new ApiException(HttpStatus.CONFLICT,"Sesion ya cerrada");
        if(s.getSeries().isEmpty())throw new ApiException(HttpStatus.CONFLICT,"Registra al menos una serie antes de finalizar");
        s.setFinalizadaEn(ahora());s.setEstado("COMPLETADA");
        s.setNotas(req==null?null:limpiar(req.notas()));
        return SesionResponse.de(sesiones.saveAndFlush(s));
    }
    @Transactional
    public SesionResponse cancelar(Long clienteId,Long sesionId){
        usuarios.bloquearPorId(clienteId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cliente no encontrado"));
        Sesion s=sesionPropia(sesionId,clienteId);
        if(!"EN_CURSO".equals(s.getEstado()))throw new ApiException(HttpStatus.CONFLICT,"Sesion ya cerrada");
        s.setEstado("CANCELADA");s.setFinalizadaEn(ahora());
        return SesionResponse.de(sesiones.saveAndFlush(s));
    }
    @Transactional(readOnly=true)
    public DetalleSesionResponse detalleSesion(Long clienteId,Long sesionId){
        Sesion s=sesionPropia(sesionId,clienteId);
        return construirDetalle(s);
    }
    @Transactional(readOnly=true)
    public DetalleSesionResponse detalleEntrenador(Long entrenadorId,Long clienteId,Long sesionId){
        autorizacionEntrenador(entrenadorId,clienteId);
        return construirDetalle(sesionPropia(sesionId,clienteId));
    }
    private DetalleSesionResponse construirDetalle(Sesion s){
        var plan=detalles.findByRutina_IdOrderByOrdenAsc(s.getAsignacion().getRutina().getId());
        var observaciones=excepciones.findBySesion_Id(s.getId()).stream().collect(
            java.util.stream.Collectors.toMap(x->x.getRutinaEjercicio().getId(),SesionExcepcion::getNota));
        var cantidades=new java.util.HashMap<Long,Integer>();
        s.getSeries().forEach(x->cantidades.merge(x.getRutinaEjercicio().getId(),1,Integer::sum));
        var ejercicios=plan.stream().map(e->new DetalleEjercicioSesionResponse(
            e.getId(),e.getEjercicio().getId(),e.getEjercicio().getNombre(),e.getOrden(),
            e.getSeriesObjetivo(),e.getRepsObjetivo(),e.getCargaObjetivoKg(),e.getDescansoSeg(),
            e.getNotas(),e.getEjercicio().getVideoUrl(),"PLAN_CONFIRMADO".equals(s.getModoRegistro()) && !observaciones.containsKey(e.getId())
              && cantidades.getOrDefault(e.getId(),0)>0,cantidades.getOrDefault(e.getId(),0),
            observaciones.get(e.getId()))).toList();
        return new DetalleSesionResponse(SesionResponse.de(s),ejercicios);
    }
    @Transactional(readOnly=true)
    public SesionResponse ver(Long clienteId,Long sesionId){return SesionResponse.de(sesionPropia(sesionId,clienteId));}
    @Transactional(readOnly=true)
    public Page<SesionResponse> misSesiones(Long clienteId,int numero,int tamano){
        return sesiones.findByCliente_Id(clienteId,paginaValidada(numero,tamano)).map(SesionResponse::de);
    }
    @Transactional(readOnly=true)
    public ResumenEntrenamientoResponse resumen(Long clienteId){
        return new ResumenEntrenamientoResponse(sesiones.countByCliente_IdAndEstado(clienteId,"COMPLETADA"),
                  sesiones.countByCliente_IdAndEstado(clienteId,"EN_CURSO"));
    }
    @Transactional(readOnly=true)
    public Page<SesionResponse> sesionesEntrenador(Long entrenadorId,Long clienteId,int numero,int tamano){
        autorizacionEntrenador(entrenadorId,clienteId);
        return sesiones.findByCliente_Id(clienteId,paginaValidada(numero,tamano)).map(SesionResponse::de);
    }
    @Transactional(readOnly=true)
    public List<PuntoProgresoResponse> progreso(Long clienteId,Long ejercicioId,int limite){
        if(ejercicioId==null || ejercicioId<=0)throw new ApiException(HttpStatus.BAD_REQUEST,"Ejercicio invalido");
        if(limite<1 || limite>100)throw new ApiException(HttpStatus.BAD_REQUEST,"Limite debe ser de 1 a 100");
        List<PuntoProgresoResponse> puntos=new ArrayList<>(series.puntosEjercicio(clienteId,ejercicioId,
                PageRequest.of(0,limite)).stream().map(PuntoProgresoResponse::de).toList());
        Collections.reverse(puntos);return puntos;
    }
    @Transactional(readOnly=true)
    public List<PuntoProgresoResponse> progresoEntrenador(Long entrenadorId,Long clienteId,Long ejercicioId,int limite){
        autorizacionEntrenador(entrenadorId,clienteId);
        return progreso(clienteId,ejercicioId,limite);
    }

    @Transactional
    public MedidaCorporalResponse registrarMedida(Long clienteId,MedidaCorporalRequest req){
        beneficios.requiereEntrenador(clienteId);
        if(req.pesoKg()==null && req.alturaCm()==null && req.cinturaCm()==null)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Proporciona al menos una medida");
        MedidaCorporal m=new MedidaCorporal();m.setCliente(cliente(clienteId));
        m.setPesoKg(req.pesoKg());m.setAlturaCm(req.alturaCm());m.setCinturaCm(req.cinturaCm());
        m.setObservacion(limpiar(req.observacion()));
        return MedidaCorporalResponse.de(medidas.saveAndFlush(m));
    }
    @Transactional(readOnly=true)
    public Page<MedidaCorporalResponse> misMedidas(Long clienteId,int numero,int tamano){
        return medidas.findByCliente_Id(clienteId,paginaValidada(numero,tamano)).map(MedidaCorporalResponse::de);
    }
    private static Pageable paginaValidada(int numero,int tamano){
        if(numero<0 || tamano<1 || tamano>100)throw new ApiException(HttpStatus.BAD_REQUEST,"Paginacion invalida");
        return pagina(numero,tamano);
    }
    private static String limpiar(String v){return v==null||v.isBlank()?null:v.strip();}
}
