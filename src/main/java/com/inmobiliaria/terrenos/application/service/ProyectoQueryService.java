package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.proyecto.ProyectoResponse;
import com.inmobiliaria.terrenos.application.port.in.ConsultarProyectoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Proyecto;
import com.inmobiliaria.terrenos.domain.enums.EstadoProyecto;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.interfaces.mapper.ProyectoMapper;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Servicio de consultas de proyectos inmobiliarios (CQRS Query).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProyectoQueryService implements ConsultarProyectoUseCase {

    private final ProyectoRepository proyectoRepository;
    private final ProyectoMapper proyectoMapper;
    private final ExecutionContextPort executionContextPort;

    private Long getTenantId() {
        return executionContextPort.requireTenantId();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProyectoResponse> listarProyectos() {
        Long tenantId = getTenantId();
        log.debug("Listando proyectos para tenant: {}", tenantId);
        return proyectoMapper.toResponseList(proyectoRepository.findByTenantIdAndDeletedFalse(tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProyectoResponse> listarProyectosPaginado(
            EstadoProyecto estado,
            Boolean disponibles,
            Boolean activos,
            Pageable pageable) {
        Long tenantId = getTenantId();
        log.debug("Listando proyectos paginados para tenant: {} con estado: {}, disponibles: {}, activos: {}",
                tenantId, estado, disponibles, activos);

        Page<Proyecto> proyectosPage;
        if (Boolean.TRUE.equals(activos)) {
            proyectosPage = proyectoRepository.findProyectosActivos(tenantId, pageable);
        } else if (Boolean.TRUE.equals(disponibles)) {
            proyectosPage = proyectoRepository.findProyectosConTerrenosDisponibles(tenantId, pageable);
        } else if (estado != null) {
            proyectosPage = proyectoRepository.findByTenantIdAndEstadoAndDeletedFalse(tenantId, estado, pageable);
        } else {
            proyectosPage = proyectoRepository.findByTenantIdAndDeletedFalse(tenantId, pageable);
        }

        return PagedResponse.of(proyectosPage, proyectoMapper.toResponseList(proyectosPage.getContent()));
    }

    @Override
    @Transactional(readOnly = true)
    public ProyectoResponse obtenerProyecto(Long id) {
        Long tenantId = getTenantId();
        log.debug("Obteniendo proyecto {} para tenant: {}", id, tenantId);
        Proyecto proyecto = proyectoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado con id: " + id));
        return proyectoMapper.toResponse(proyecto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProyectoResponse> listarProyectosPorEstado(EstadoProyecto estado) {
        Long tenantId = getTenantId();
        log.debug("Listando proyectos con estado {} para tenant: {}", estado, tenantId);
        return proyectoMapper.toResponseList(
                proyectoRepository.findByTenantIdAndEstadoAndDeletedFalse(tenantId, estado));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProyectoResponse> listarProyectosConTerrenosDisponibles() {
        Long tenantId = getTenantId();
        log.debug("Listando proyectos con terrenos disponibles para tenant: {}", tenantId);
        return proyectoMapper.toResponseList(proyectoRepository.findProyectosConTerrenosDisponibles(tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProyectoResponse> listarProyectosActivos() {
        Long tenantId = getTenantId();
        log.debug("Listando proyectos activos para tenant: {}", tenantId);
        return proyectoMapper.toResponseList(proyectoRepository.findProyectosActivos(tenantId));
    }
}
