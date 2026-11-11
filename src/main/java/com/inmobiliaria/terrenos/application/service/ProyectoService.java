package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.proyecto.CreateProyectoRequest;
import com.inmobiliaria.terrenos.application.dto.proyecto.ProyectoResponse;
import com.inmobiliaria.terrenos.application.dto.proyecto.UpdateProyectoRequest;
import com.inmobiliaria.terrenos.application.port.in.GestionarProyectoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Proyecto;
import com.inmobiliaria.terrenos.domain.enums.EstadoProyecto;
import com.inmobiliaria.terrenos.domain.enums.TipoPrecio;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.interfaces.mapper.ProyectoMapper;
import com.inmobiliaria.terrenos.shared.exception.ProyectoException;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio de gestión (comandos) de proyectos inmobiliarios (CQRS Command).
 *
 * @author Kevin
 * @version 2.1.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProyectoService implements GestionarProyectoUseCase {

    private final ProyectoRepository proyectoRepository;
    private final ProyectoMapper proyectoMapper;
    private final ExecutionContextPort executionContextPort;

    private Long getTenantId() {
        return executionContextPort.requireTenantId();
    }

    @Override
    @Transactional
    public ProyectoResponse crearProyecto(CreateProyectoRequest request) {
        Long tenantId = getTenantId();
        log.info("Creando proyecto '{}' para tenant: {}", request.getNombre(), tenantId);

        if (proyectoRepository.existsByTenantIdAndNombreIgnoreCaseAndDeletedFalse(tenantId, request.getNombre())) {
            throw ProyectoException.nombreDuplicado(request.getNombre());
        }

        Proyecto proyecto = proyectoMapper.toEntity(request);
        proyecto.setTenantId(tenantId);

        aplicarEstadoCompatibilidad(
                proyecto,
                request.getEstadoProyecto(),
                request.getEstado(),
                request.getEstadoProvincia(),
                request.getUbicacion(),
                "Estado"
        );

        String defaultUbicacion = resolverTextoUbicacion(request.getUbicacion());
        if ((proyecto.getEstado() == null || proyecto.getEstado().isBlank())
                && request.getEstadoProvincia() != null && !request.getEstadoProvincia().isBlank()) {
            proyecto.setEstado(request.getEstadoProvincia());
        }
        proyecto.normalizarValoresPorDefecto(defaultUbicacion, defaultTipoPrecio());

        Proyecto proyectoGuardado = proyectoRepository.save(proyecto);
        log.info("Proyecto creado con id: {}", proyectoGuardado.getId());

        return proyectoMapper.toResponse(proyectoGuardado);
    }

    @Override
    @Transactional
    public ProyectoResponse actualizarProyecto(Long id, UpdateProyectoRequest request) {
        Long tenantId = getTenantId();
        log.info("Actualizando proyecto {} para tenant: {}", id, tenantId);

        Proyecto proyecto = proyectoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado con id: " + id));

        if (request.getNombre() != null && !request.getNombre().isBlank()
                && proyectoRepository.existsByNombreExcludingId(tenantId, request.getNombre(), id)) {
            throw ProyectoException.nombreDuplicado(request.getNombre());
        }

        String estadoGeoPrevio = proyecto.getEstado();
        proyectoMapper.updateEntityFromRequest(request, proyecto);

        String fallbackEstadoGeo = (estadoGeoPrevio != null && !estadoGeoPrevio.isBlank()) ? estadoGeoPrevio : "Estado";
        aplicarEstadoCompatibilidad(
                proyecto,
                request.getEstadoProyecto(),
                request.getEstado(),
                request.getEstadoProvincia(),
                request.getUbicacion(),
                fallbackEstadoGeo
        );

        if (request.getUbicacion() != null && !request.getUbicacion().isBlank()
                && (request.getDireccion() == null || request.getDireccion().isBlank())) {
            proyecto.setDireccion(request.getUbicacion());
        }

        proyecto.normalizarValoresPorDefecto(resolverTextoUbicacion(request.getUbicacion()), defaultTipoPrecio());

        Proyecto proyectoActualizado = proyectoRepository.save(proyecto);
        log.info("Proyecto {} actualizado exitosamente", id);

        return proyectoMapper.toResponse(proyectoActualizado);
    }

    @Override
    @Transactional
    public void eliminarProyecto(Long id) {
        Long tenantId = getTenantId();
        log.info("Eliminando proyecto {} para tenant: {}", id, tenantId);

        Proyecto proyecto = proyectoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado con id: " + id));

        proyecto.validarEliminacion();
        proyecto.softDelete();
        proyectoRepository.save(proyecto);

        log.info("Proyecto {} eliminado exitosamente", id);
    }

    @Override
    @Transactional
    public ProyectoResponse cambiarEstado(Long id, EstadoProyecto nuevoEstado) {
        Long tenantId = getTenantId();
        log.info("Cambiando estado del proyecto {} a {} para tenant: {}", id, nuevoEstado, tenantId);

        Proyecto proyecto = proyectoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado con id: " + id));

        proyecto.cambiarEstadoValidado(nuevoEstado);
        Proyecto proyectoActualizado = proyectoRepository.save(proyecto);

        log.info("Estado del proyecto {} cambiado a {}", id, nuevoEstado);
        return proyectoMapper.toResponse(proyectoActualizado);
    }

    private void aplicarEstadoCompatibilidad(
            Proyecto proyecto,
            EstadoProyecto estadoExplicito,
            String estadoTexto,
            String estadoProvincia,
            String ubicacion,
            String fallbackGeo) {
        if (estadoExplicito != null || estadoTexto == null) {
            return;
        }
        EstadoProyecto parsedEstado = parseEstadoProyecto(estadoTexto);
        if (parsedEstado == null) {
            return;
        }
        proyecto.setEstadoProyecto(parsedEstado);
        String estadoGeo = (estadoProvincia != null && !estadoProvincia.isBlank())
                ? estadoProvincia
                : ((ubicacion != null && !ubicacion.isBlank()) ? ubicacion : fallbackGeo);
        proyecto.setEstado(estadoGeo);
    }

    private String resolverTextoUbicacion(String ubicacion) {
        return (ubicacion != null && !ubicacion.isBlank()) ? ubicacion : "Sin especificar";
    }

    private EstadoProyecto parseEstadoProyecto(String estadoStr) {
        if (estadoStr == null || estadoStr.isBlank()) {
            return null;
        }
        String normalized = estadoStr.trim().toUpperCase();
        for (EstadoProyecto ep : EstadoProyecto.values()) {
            if (ep.name().equalsIgnoreCase(normalized)) {
                return ep;
            }
        }
        return switch (normalized) {
            case "ACTIVO", "EN_VENTA" -> {
                for (EstadoProyecto ep : EstadoProyecto.values()) {
                    if (ep.name().equals("ACTIVO") || ep.name().equals("EN_VENTA")) {
                        yield ep;
                    }
                }
                yield EstadoProyecto.EN_VENTA;
            }
            case "EN_CONSTRUCCION" -> EstadoProyecto.PLANIFICACION;
            case "FINALIZADO", "VENDIDO", "AGOTADO" -> EstadoProyecto.AGOTADO;
            default -> null;
        };
    }

    private TipoPrecio defaultTipoPrecio() {
        for (TipoPrecio tp : TipoPrecio.values()) {
            if (tp.name().equals("POR_M2")) {
                return tp;
            }
        }
        return TipoPrecio.VARIABLE;
    }
}
