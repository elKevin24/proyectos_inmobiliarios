package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.terreno.TerrenoResponse;
import com.inmobiliaria.terrenos.application.port.in.ConsultarTerrenoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.interfaces.mapper.TerrenoMapper;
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
 * Servicio de consultas de terrenos/lotes (CQRS Query).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TerrenoQueryService implements ConsultarTerrenoUseCase {

    private final TerrenoRepository terrenoRepository;
    private final ProyectoRepository proyectoRepository;
    private final TerrenoMapper terrenoMapper;
    private final ExecutionContextPort executionContextPort;

    private Long getTenantId() {
        return executionContextPort.requireTenantId();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<TerrenoResponse> listarTerrenosPaginado(Pageable pageable) {
        Long tenantId = getTenantId();
        Page<Terreno> terrenosPage = terrenoRepository.findByTenantIdAndDeletedFalse(tenantId, pageable);
        return PagedResponse.of(terrenosPage, terrenoMapper.toResponseList(terrenosPage.getContent()));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<TerrenoResponse> listarTerrenosPorProyectoPaginado(Long proyectoId, Pageable pageable) {
        Long tenantId = getTenantId();
        proyectoRepository.findByIdAndTenantIdAndDeletedFalse(proyectoId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado con id: " + proyectoId));
        Page<Terreno> terrenosPage = terrenoRepository
                .findByTenantIdAndProyectoIdAndDeletedFalseOrderByNumeroLoteAsc(tenantId, proyectoId, pageable);
        return PagedResponse.of(terrenosPage, terrenoMapper.toResponseList(terrenosPage.getContent()));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<TerrenoResponse> listarTerrenosPorEstadoPaginado(EstadoTerreno estado, Pageable pageable) {
        Long tenantId = getTenantId();
        Page<Terreno> terrenosPage = terrenoRepository.findByTenantIdAndEstadoAndDeletedFalse(tenantId, estado, pageable);
        return PagedResponse.of(terrenosPage, terrenoMapper.toResponseList(terrenosPage.getContent()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TerrenoResponse> listarTerrenos() {
        Long tenantId = getTenantId();
        log.debug("Listando terrenos para tenant: {}", tenantId);
        return terrenoMapper.toResponseList(terrenoRepository.findByTenantIdAndDeletedFalse(tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TerrenoResponse> listarTerrenosPorProyecto(Long proyectoId) {
        Long tenantId = getTenantId();
        log.debug("Listando terrenos del proyecto {} para tenant: {}", proyectoId, tenantId);
        proyectoRepository.findByIdAndTenantIdAndDeletedFalse(proyectoId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado con id: " + proyectoId));
        return terrenoMapper.toResponseList(
                terrenoRepository.findByTenantIdAndProyectoIdAndDeletedFalseOrderByNumeroLoteAsc(tenantId, proyectoId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TerrenoResponse> listarTerrenosPorEstado(EstadoTerreno estado) {
        Long tenantId = getTenantId();
        log.debug("Listando terrenos con estado {} para tenant: {}", estado, tenantId);
        return terrenoMapper.toResponseList(
                terrenoRepository.findByTenantIdAndEstadoAndDeletedFalse(tenantId, estado));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TerrenoResponse> listarTerrenosDisponibles(Long proyectoId) {
        Long tenantId = getTenantId();
        log.debug("Listando terrenos disponibles del proyecto {} para tenant: {}", proyectoId, tenantId);
        return terrenoMapper.toResponseList(
                terrenoRepository.findTerrenosDisponiblesPorProyecto(tenantId, proyectoId));
    }

    @Override
    @Transactional(readOnly = true)
    public TerrenoResponse obtenerTerreno(Long id) {
        Long tenantId = getTenantId();
        log.debug("Obteniendo terreno {} para tenant: {}", id, tenantId);
        Terreno terreno = terrenoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Terreno no encontrado con id: " + id));
        return terrenoMapper.toResponse(terreno);
    }
}
