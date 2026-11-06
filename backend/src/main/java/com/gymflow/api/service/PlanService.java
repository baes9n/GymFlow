package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.Plan;
import com.gymflow.api.repository.PlanRepository;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanService {
    private final PlanRepository planes;

    public PlanService(PlanRepository planes) { this.planes = planes; }

    public static Pageable paginacion(int pagina, int tamano) {
        if (pagina < 0 || tamano < 1 || tamano > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La pagina debe ser >= 0 y el tamano debe estar entre 1 y 50");
        }
        return PageRequest.of(pagina, tamano, Sort.by(Sort.Direction.DESC, "id"));
    }

    @Transactional(readOnly = true)
    public Page<PlanResponse> listar(boolean soloActivos, String buscar, int pagina, int tamano) {
        String filtro = buscar == null ? "" : buscar.strip();
        if (filtro.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La busqueda no debe superar 100 caracteres");
        }
        return planes.buscar(soloActivos, filtro, paginacion(pagina, tamano))
                .map(PlanResponse::de);
    }

    @Transactional(readOnly = true)
    public Page<PlanResponse> anteriores(String buscar,int pagina,int tamano){
        String filtro=buscar==null?"":buscar.strip();
        if(filtro.length()>100) throw new ApiException(HttpStatus.BAD_REQUEST,"Búsqueda demasiado larga");
        return planes.listarLegados(com.gymflow.api.model.enums.NivelMembresia.LEGACY,
            filtro,paginacion(pagina,tamano)).map(PlanResponse::de);
    }

    @Transactional(readOnly = true)
    public java.util.List<PlanResponse> niveles(boolean soloActivos) {
        return planes.findByNivelNotOrderByPrecioUsdAsc(com.gymflow.api.model.enums.NivelMembresia.LEGACY)
            .stream().filter(p -> !soloActivos || p.isActivo()).map(PlanResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public CotizacionMembresia cotizar(Long id, Integer meses) {
        Plan p = cargar(id);
        if (!p.isActivo()) throw new ApiException(HttpStatus.NOT_FOUND, "Plan no disponible");
        return CotizacionMembresia.calcular(p, meses);
    }

    @Transactional(readOnly = true)
    public PlanResponse obtener(Long id, boolean publico) {
        Plan plan = cargar(id);
        if (publico && !plan.isActivo()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Plan no disponible");
        }
        return PlanResponse.de(plan);
    }

    @Transactional
    public PlanResponse crear(PlanRequest req) {
        String nombre = normalizarNombre(req.nombre());
        if (planes.findByNombreIgnoreCase(nombre).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe un plan con ese nombre");
        }
        Plan plan = new Plan();
        aplicar(plan, req, nombre);
        return PlanResponse.de(planes.saveAndFlush(plan));
    }

    @Transactional
    public PlanResponse actualizar(Long id, PlanRequest req) {
        Plan plan = cargar(id);
        String nombre = normalizarNombre(req.nombre());
        if (planes.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe otro plan con ese nombre");
        }
        if (plan.getNivel() != com.gymflow.api.model.enums.NivelMembresia.LEGACY
            && req.duracionDias() != 30) throw new ApiException(HttpStatus.BAD_REQUEST, "Los niveles de servicio tienen precio mensual de 30 días");
        // El plan no se elimina: pagos futuros guardaran importe y duracion aplicados.
        aplicar(plan, req, nombre);
        return PlanResponse.de(planes.saveAndFlush(plan));
    }

    @Transactional
    public PlanResponse cambiarEstado(Long id, EstadoPlanRequest req) {
        Plan plan = cargar(id);
        plan.setActivo(req.activo());
        return PlanResponse.de(planes.saveAndFlush(plan));
    }

    private Plan cargar(Long id) {
        return planes.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Plan no encontrado"));
    }

    private static String normalizarNombre(String value) {
        // El DTO exige nombre no vacio; trim garantiza unicidad consistente.
        return value.strip();
    }

    private static void aplicar(Plan plan, PlanRequest req, String nombre) {
        plan.setNombre(nombre);
        plan.setDescripcion(req.descripcion() == null || req.descripcion().isBlank()
                ? null : req.descripcion().strip());
        plan.setPrecioUsd(req.precioUsd());
        plan.setDuracionDias(req.duracionDias());
    }
}
