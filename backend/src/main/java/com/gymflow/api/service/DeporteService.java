package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.*;
import com.gymflow.api.model.enums.RolUsuario;
import com.gymflow.api.repository.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeporteService {
    private final UsuarioRepository usuarios;
    private final EntrenadorClienteRepository relaciones;
    private final EjercicioRepository ejercicios;
    private final RutinaRepository rutinas;
    private final AsignacionRutinaRepository asignaciones;
    private final BeneficiosService beneficios;
    private NotificacionService notificaciones;
    @org.springframework.beans.factory.annotation.Autowired
    public void notificaciones(NotificacionService n){this.notificaciones=n;}


    public DeporteService(UsuarioRepository usuarios,EntrenadorClienteRepository relaciones,
          EjercicioRepository ejercicios,RutinaRepository rutinas,
          AsignacionRutinaRepository asignaciones, BeneficiosService beneficios){
        this.usuarios=usuarios;this.relaciones=relaciones;this.ejercicios=ejercicios;
        this.rutinas=rutinas;this.asignaciones=asignaciones;this.beneficios=beneficios;
    }

    private Usuario usuarioActivo(Long id,RolUsuario rol){
        Usuario u=usuarios.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Usuario no encontrado"));
        if(u.getRol()!=rol || !u.isActivo()) throw new ApiException(HttpStatus.CONFLICT,"El usuario no tiene el rol requerido o esta inactivo");
        return u;
    }
    private Usuario clienteBloqueado(Long id){
        if(id==null || id<=0) throw new ApiException(HttpStatus.BAD_REQUEST,"clienteId invalido");
        Usuario u=usuarios.bloquearPorId(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cliente no encontrado"));
        if(u.getRol()!=RolUsuario.CLIENTE || !u.isActivo()) throw new ApiException(HttpStatus.CONFLICT,"Cliente inactivo o con rol incorrecto");
        return u;
    }
    private void comprobarRelacion(Long entrenadorId,Long clienteId){
        if(!relaciones.existsByEntrenador_IdAndCliente_IdAndActivoTrue(entrenadorId,clienteId))
            throw new ApiException(HttpStatus.FORBIDDEN,"Este cliente no esta asignado al entrenador");
    }
    private void comprobarMembresia(Long clienteId){
        beneficios.requiereEntrenador(clienteId);
    }

    // Bloquear la fila del CLIENTE permite serializar altas, bajas y asignaciones
    // entre instancias de backend sobre una misma base de datos.
    @Transactional
    public RelacionEntrenadorResponse vincular(Long entrenadorId,Long clienteId){
        Usuario cliente=clienteBloqueado(clienteId);
        Usuario entrenador=usuarioActivo(entrenadorId,RolUsuario.ENTRENADOR);
        beneficios.requiereEntrenador(clienteId);
        EntrenadorCliente relacion=relaciones.findByEntrenador_IdAndCliente_Id(entrenadorId,clienteId).orElse(null);
        if(relacion!=null && relacion.isActivo()) throw new ApiException(HttpStatus.CONFLICT,"Cliente ya asignado a este entrenador");
        if(relacion==null){relacion=new EntrenadorCliente();relacion.setEntrenador(entrenador);relacion.setCliente(cliente);}
        relacion.setActivo(true);relacion.setDesasignadoEn(null);
        relacion.setAsignadoEn(OffsetDateTime.now(ZoneOffset.UTC));
        var guardada=relaciones.saveAndFlush(relacion);
        if(notificaciones!=null){
            notificaciones.emitir(clienteId,"ENTRENADORES","Tienes un entrenador asignado",
              "Tu entrenador "+entrenador.getNombre()+" "+entrenador.getApellido()+" ya puede ayudarte con tus rutinas.",
              "/sistema/panel","entrenador-vinculado:"+guardada.getId()+":"+guardada.getAsignadoEn());
            notificaciones.emitir(entrenadorId,"ENTRENADORES","Nuevo alumno asignado",
              "Se ha vinculado el alumno "+cliente.getNombre()+" "+cliente.getApellido()+" a tu seguimiento.","/sistema/alumnos?cliente="+clienteId,
              "nuevo-alumno:"+guardada.getId()+":"+guardada.getAsignadoEn());
        }
        return RelacionEntrenadorResponse.de(guardada);
    }
    @Transactional
    public RelacionEntrenadorResponse desvincular(Long entrenadorId,Long clienteId){
        clienteBloqueado(clienteId);
        EntrenadorCliente r=relaciones.findByEntrenador_IdAndCliente_Id(entrenadorId,clienteId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Relacion inexistente"));
        if(!r.isActivo()) throw new ApiException(HttpStatus.CONFLICT,"Relacion ya inactiva");
        r.setActivo(false);r.setDesasignadoEn(OffsetDateTime.now(ZoneOffset.UTC));
        var guardada=relaciones.saveAndFlush(r);
        if(notificaciones!=null){
            notificaciones.emitir(clienteId,"ENTRENADORES","Cambio en tu seguimiento",
              "Tu vinculación con un entrenador ha finalizado.","/sistema/panel",
              "entrenador-desvinculado:"+guardada.getId()+":"+guardada.getDesasignadoEn());
            notificaciones.emitir(entrenadorId,"ENTRENADORES","Un alumno fue desvinculado",
              "Terminó la vinculación con "+r.getCliente().getNombre()+" "+r.getCliente().getApellido()+".","/sistema/alumnos?cliente="+clienteId,
              "alumno-desvinculado:"+guardada.getId()+":"+guardada.getDesasignadoEn());
        }
        return RelacionEntrenadorResponse.de(guardada);
    }
    @Transactional(readOnly=true)
    public Page<RelacionEntrenadorResponse> clientesEntrenador(Long entrenadorId,int pagina,int tamano){
        return relaciones.findByEntrenador_IdAndActivoTrue(entrenadorId,pagina(pagina,tamano))
            .map(RelacionEntrenadorResponse::de);
    }
    @Transactional(readOnly=true)
    public Page<RelacionEntrenadorResponse> entrenadoresCliente(Long clienteId,int pagina,int tamano){
        return relaciones.findByCliente_IdAndActivoTrue(clienteId,pagina(pagina,tamano))
            .map(RelacionEntrenadorResponse::de);
    }

    @Transactional
    public EjercicioResponse crearEjercicio(EjercicioRequest req,Long entrenadorId){
        Usuario entrenador=usuarioActivo(entrenadorId,RolUsuario.ENTRENADOR);
        Ejercicio e=new Ejercicio();
        e.setNombre(req.nombre().strip());e.setDescripcion(limpiar(req.descripcion()));
        e.setGrupoMuscular(req.grupoMuscular().strip());e.setEquipo(limpiar(req.equipo()));
        e.setVideoUrl(validarVideo(req.videoUrl()));
        e.setCreadoPor(entrenador);return EjercicioResponse.de(ejercicios.saveAndFlush(e));
    }
    @Transactional
    public EjercicioResponse actualizarVideo(Long id,String videoUrl,Long entrenadorId){
        var entrenador=usuarioActivo(entrenadorId,RolUsuario.ENTRENADOR);
        var ejercicio=ejercicios.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Ejercicio no encontrado"));
        if(ejercicio.getCreadoPor()==null || !ejercicio.getCreadoPor().getId().equals(entrenador.getId()))
            throw new ApiException(HttpStatus.FORBIDDEN,"Solo el creador puede actualizar este video");
        ejercicio.setVideoUrl(validarVideo(videoUrl));
        return EjercicioResponse.de(ejercicios.saveAndFlush(ejercicio));
    }
    private static String validarVideo(String url){
        if(url==null||url.isBlank())return null;
        String value=url.strip();
        if(value.length()>400 || !value.startsWith("https://"))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Utiliza un enlace HTTPS valido de YouTube");
        try{
            java.net.URI uri=java.net.URI.create(value);
            String host=uri.getHost()==null?"":uri.getHost().toLowerCase(java.util.Locale.ROOT);
            if(!java.util.Set.of("www.youtube.com","youtube.com","m.youtube.com","youtu.be","www.youtube-nocookie.com").contains(host))
                throw new IllegalArgumentException();
            String id=null;
            if(host.equals("youtu.be"))id=uri.getPath().replaceFirst("^/","");
            else if(uri.getPath().startsWith("/embed/")||uri.getPath().startsWith("/shorts/"))
                id=uri.getPath().split("/")[2];
            else if(uri.getPath().equals("/watch") && uri.getRawQuery()!=null)
                for(String param:uri.getRawQuery().split("&"))if(param.startsWith("v="))id=param.substring(2);
            if(id==null||!id.matches("[a-zA-Z0-9_-]{11}"))throw new IllegalArgumentException();
            return "https://www.youtube.com/watch?v="+id;
        }catch(Exception e){throw new ApiException(HttpStatus.BAD_REQUEST,"Enlace de YouTube no valido");}
    }
    @Transactional(readOnly=true)
    public Page<EjercicioResponse> listarEjercicios(String buscar,int pagina,int tamano){
        String filtro=buscar==null?"":buscar.strip();
        if(filtro.length()>100)throw new ApiException(HttpStatus.BAD_REQUEST,"Busqueda demasiado larga");
        return ejercicios.buscarActivos(filtro,pagina(pagina,tamano)).map(EjercicioResponse::de);
    }

    @Transactional
    public RutinaResponse crearRutina(RutinaRequest req,Long entrenadorId){
        Usuario entrenador=usuarioActivo(entrenadorId,RolUsuario.ENTRENADOR);
        Rutina rutina=new Rutina();rutina.setEntrenador(entrenador);
        rutina.setNombre(req.nombre().strip());rutina.setDescripcion(limpiar(req.descripcion()));
        Set<Integer> ordenes=new HashSet<>();
        Set<Long> idsEjercicio=new HashSet<>();
        for(RutinaEjercicioRequest item:req.ejercicios()){
            if(!ordenes.add(item.orden())) throw new ApiException(HttpStatus.BAD_REQUEST,"Orden duplicado en la rutina");
            if(!idsEjercicio.add(item.ejercicioId())) throw new ApiException(HttpStatus.BAD_REQUEST,"Ejercicio duplicado en la rutina");
            Ejercicio ejercicio=ejercicios.findById(item.ejercicioId())
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Ejercicio no encontrado"));
            if(!ejercicio.isActivo()) throw new ApiException(HttpStatus.CONFLICT,"Ejercicio inactivo");
            RutinaEjercicio detalle=new RutinaEjercicio();
            detalle.setRutina(rutina);detalle.setEjercicio(ejercicio);detalle.setOrden(item.orden());
            detalle.setSeriesObjetivo(item.seriesObjetivo());detalle.setRepsObjetivo(item.repsObjetivo());
            detalle.setDescansoSeg(item.descansoSeg());detalle.setCargaObjetivoKg(item.cargaObjetivoKg());
            detalle.setNotas(limpiar(item.notas()));rutina.getEjercicios().add(detalle);
        }
        Rutina guardada=rutinas.saveAndFlush(rutina);
        return RutinaResponse.de(guardada);
    }

    @Transactional
    public RutinaResponse actualizarRutina(Long rutinaId,Long entrenadorId,RutinaRequest req){
        Rutina rutina=rutinas.findByIdAndEntrenador_Id(rutinaId,entrenadorId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Rutina no encontrada"));
        if(!rutina.isActiva()) throw new ApiException(HttpStatus.CONFLICT,"No se puede editar una rutina archivada");
        // Nunca cambiar ni eliminar ejercicios utilizados por sesiones de alumnos.
        if(asignaciones.existsByRutina_Id(rutinaId)){
            if(!mismosEjercicios(rutina,req))
                throw new ApiException(HttpStatus.CONFLICT,"La rutina ya fue asignada. Puedes cambiar su nombre y descripción, o duplicarla para modificar ejercicios sin alterar entrenamientos existentes.");
            rutina.setNombre(req.nombre().strip());rutina.setDescripcion(limpiar(req.descripcion()));
            return RutinaResponse.de(rutinas.saveAndFlush(rutina));
        }
        // Validar todos los ejercicios antes de modificar los detalles persistidos.
        var nuevos=crearDetalles(rutina,req);
        rutina.setNombre(req.nombre().strip());rutina.setDescripcion(limpiar(req.descripcion()));
        rutina.getEjercicios().clear();
        rutinas.saveAndFlush(rutina); // elimina huérfanos y libera el índice único por orden
        rutina.getEjercicios().addAll(nuevos);
        return RutinaResponse.de(rutinas.saveAndFlush(rutina));
    }
    private boolean mismosEjercicios(Rutina rutina,RutinaRequest req){
        if(rutina.getEjercicios().size()!=req.ejercicios().size())return false;
        for(int i=0;i<req.ejercicios().size();i++){
            var old=rutina.getEjercicios().get(i);var nuevo=req.ejercicios().get(i);
            if(!old.getEjercicio().getId().equals(nuevo.ejercicioId()) || old.getOrden()!=nuevo.orden()
                ||old.getSeriesObjetivo()!=nuevo.seriesObjetivo()||old.getRepsObjetivo()!=nuevo.repsObjetivo()
                ||old.getDescansoSeg()!=nuevo.descansoSeg()
                ||(old.getCargaObjetivoKg()==null? (nuevo.cargaObjetivoKg()!=null && nuevo.cargaObjetivoKg().compareTo(java.math.BigDecimal.ZERO)!=0):
                  nuevo.cargaObjetivoKg()==null||old.getCargaObjetivoKg().compareTo(nuevo.cargaObjetivoKg())!=0)
                ||!java.util.Objects.equals(old.getNotas(),limpiar(nuevo.notas())))return false;
        }
        return true;
    }
    private java.util.List<RutinaEjercicio> crearDetalles(Rutina rutina,RutinaRequest req){
        if(req.ejercicios()==null||req.ejercicios().isEmpty()||req.ejercicios().size()>30)
           throw new ApiException(HttpStatus.BAD_REQUEST,"La rutina debe tener entre 1 y 30 ejercicios");
        Set<Integer> ordenes=new HashSet<>();Set<Long> ids=new HashSet<>();
        var resultado=new java.util.ArrayList<RutinaEjercicio>();
        for(RutinaEjercicioRequest item:req.ejercicios()){
            if(!ordenes.add(item.orden())||!ids.add(item.ejercicioId()))
                throw new ApiException(HttpStatus.BAD_REQUEST,"Hay ejercicios u órdenes duplicados");
            Ejercicio ejercicio=ejercicios.findById(item.ejercicioId())
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Ejercicio no encontrado"));
            if(!ejercicio.isActivo())throw new ApiException(HttpStatus.CONFLICT,"Ejercicio inactivo");
            RutinaEjercicio detalle=new RutinaEjercicio();detalle.setRutina(rutina);detalle.setEjercicio(ejercicio);
            detalle.setOrden(item.orden());detalle.setSeriesObjetivo(item.seriesObjetivo());
            detalle.setRepsObjetivo(item.repsObjetivo());detalle.setDescansoSeg(item.descansoSeg());
            detalle.setCargaObjetivoKg(item.cargaObjetivoKg());detalle.setNotas(limpiar(item.notas()));
            resultado.add(detalle);
        }
        return resultado;
    }
    @Transactional
    public void eliminarRutina(Long rutinaId,Long entrenadorId){
        // Compatibilidad con clientes antiguos que aún usan DELETE: retirar siempre archiva.
        // Nunca borrar físicamente rutinas, incluso si todavía no tienen asignaciones.
        Rutina rutina=rutinas.findByIdAndEntrenador_Id(rutinaId,entrenadorId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Rutina no encontrada"));
        if(!rutina.isActiva()) throw new ApiException(HttpStatus.CONFLICT,"La rutina ya esta archivada");
        rutina.setActiva(false);
        rutinas.saveAndFlush(rutina);
        notificarCambioCatalogo(rutinaId,"La rutina quedó archivada", "temporalmente no está disponible", "archivada");
    }

    @Transactional(readOnly=true)
    public Page<RutinaResponse> listarRutinas(Long entrenadorId,int pagina,int tamano){
        // El entrenador debe poder consultar tanto las rutinas activas como las archivadas.
        return rutinas.findByEntrenador_Id(entrenadorId,pagina(pagina,tamano)).map(RutinaResponse::de);
    }
    @Transactional(readOnly=true)
    public RutinaResponse obtenerRutina(Long rutinaId,Long entrenadorId){
        return RutinaResponse.de(rutinas.findByIdAndEntrenador_Id(rutinaId,entrenadorId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Rutina no encontrada")));
    }
    @Transactional
    public RutinaResponse archivarRutina(Long rutinaId,Long entrenadorId){
        Rutina r=rutinas.findByIdAndEntrenador_Id(rutinaId,entrenadorId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Rutina no encontrada"));
        if(!r.isActiva()) throw new ApiException(HttpStatus.CONFLICT,"La rutina ya esta archivada");
        r.setActiva(false);var archivada=rutinas.saveAndFlush(r);
        notificarCambioCatalogo(rutinaId,"La rutina quedó archivada", "temporalmente no está disponible", "archivada");
        return RutinaResponse.de(archivada);
    }
    @Transactional
    public RutinaResponse reactivarRutina(Long rutinaId,Long entrenadorId){
        Rutina r=rutinas.findByIdAndEntrenador_Id(rutinaId,entrenadorId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Rutina no encontrada"));
        if(r.isActiva()) throw new ApiException(HttpStatus.CONFLICT,"La rutina ya esta activa");
        r.setActiva(true);var reactivada=rutinas.saveAndFlush(r);
        notificarCambioCatalogo(rutinaId,"Una rutina volvió a estar disponible", "ya está disponible nuevamente", "reactivada");
        return RutinaResponse.de(reactivada);
    }
    @Transactional
    public AsignacionDeportivaResponse asignarRutina(Long rutinaId,Long clienteId,Long entrenadorId){
        Usuario cliente=clienteBloqueado(clienteId);
        Rutina r=rutinas.findByIdAndEntrenador_Id(rutinaId,entrenadorId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Rutina inexistente o de otro entrenador"));
        if(!r.isActiva()) throw new ApiException(HttpStatus.CONFLICT,"Rutina archivada");
        comprobarRelacion(entrenadorId,clienteId);
        comprobarMembresia(clienteId);
        if(asignaciones.existsByRutina_IdAndCliente_IdAndEstado(rutinaId,clienteId,"ACTIVA"))
            throw new ApiException(HttpStatus.CONFLICT,"La rutina ya esta asignada a este cliente");
        AsignacionRutina asignacion=new AsignacionRutina();
        asignacion.setRutina(r);asignacion.setCliente(cliente);asignacion.setEntrenador(r.getEntrenador());
        var creada=asignaciones.saveAndFlush(asignacion);
        if(notificaciones!=null)notificaciones.emitir(clienteId,"RUTINAS","Tienes una rutina nueva",
          "Tu entrenador te asignó la rutina: "+r.getNombre()+". Revisa sus ejercicios y objetivos.","/sistema/rutinas?rutina="+r.getId(),
          "rutina-asignada:"+creada.getId());
        return AsignacionDeportivaResponse.de(creada);
    }
    /**
     * Retirar un programa SOLO a un alumno; no archiva el catálogo ni elimina el historial.
     * Comparte el bloqueo de cliente con iniciar entrenamientos y asignar rutinas.
     */
    @Transactional
    public AsignacionDeportivaResponse cancelarAsignacion(Long rutinaId,Long asignacionId,Long entrenadorId){
        Long clienteId=asignaciones.clienteIdAsignacion(rutinaId,asignacionId,entrenadorId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Asignacion no encontrada"));
        usuarios.bloquearPorId(clienteId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Cliente no encontrado"));
        AsignacionRutina asignacion=asignaciones.findById(asignacionId)
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Asignacion no encontrada"));
        if(!"ACTIVA".equals(asignacion.getEstado()))
            throw new ApiException(HttpStatus.CONFLICT,"La rutina ya no esta asignada a este alumno");
        if(asignaciones.tieneSesionEnCurso(asignacionId))
            throw new ApiException(HttpStatus.CONFLICT,
                "El alumno tiene un entrenamiento en curso con esta rutina. Debe finalizarlo o cancelarlo antes de retirar la asignacion.");
        asignacion.setEstado("CANCELADA");
        asignacion.setTerminaEn(OffsetDateTime.now(ZoneOffset.UTC));
        var cancelada=asignaciones.saveAndFlush(asignacion);
        if(notificaciones!=null)notificaciones.emitir(clienteId,"RUTINAS","Se retiró una rutina",
          "Tu entrenador retiró la rutina "+asignacion.getRutina().getNombre()+" de tu planificación.",
          "/sistema/rutinas?rutina="+rutinaId,"rutina-retirada:"+cancelada.getId());
        return AsignacionDeportivaResponse.de(cancelada);
    }

    // El catálogo del cliente solo contiene rutinas activas y asignaciones vigentes.
    // Las sesiones pasadas se consultan por SeguimientoService, sin borrar el historial.
    private void notificarCambioCatalogo(Long rutinaId,String titulo,String detalle,String accion){
        if(notificaciones==null)return;
        int pagina=0;
        String evento=java.util.UUID.randomUUID().toString();
        while(true){
            var resultado=asignaciones.findByRutina_IdAndEstado(rutinaId,"ACTIVA",PageRequest.of(pagina,100,org.springframework.data.domain.Sort.by("id")));
            for(var a:resultado.getContent()){
                notificaciones.emitir(a.getCliente().getId(),"RUTINAS",titulo,
                  "La rutina "+a.getRutina().getNombre()+" "+detalle+".","/sistema/rutinas?rutina="+rutinaId,
                  "rutina-"+accion+":"+rutinaId+":"+a.getId()+":"+evento);
            }
            if(!resultado.hasNext())break;
            pagina++;
        }
    }

    @Transactional(readOnly=true)
    public Page<AsignacionDeportivaResponse> misRutinas(Long clienteId,int pagina,int tamano){
        beneficios.requiereEntrenador(clienteId);
        return asignaciones.listarDisponiblesCliente(clienteId,pagina(pagina,tamano)).map(AsignacionDeportivaResponse::de);
    }
    @Transactional(readOnly=true)
    public Page<AsignacionDeportivaResponse> asignacionesRutina(Long entrenadorId,Long rutinaId,int pagina,int tamano){
        obtenerRutina(rutinaId,entrenadorId);
        return asignaciones.listarVisiblesParaEntrenador(entrenadorId,rutinaId,pagina(pagina,tamano)).map(AsignacionDeportivaResponse::de);
    }
    private static Pageable pagina(int p,int t){return PlanService.paginacion(p,t);}
    private static String limpiar(String s){return s==null||s.isBlank()?null:s.strip();}
}
