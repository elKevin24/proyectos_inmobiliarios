package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.venta.VentaResponse;
import com.inmobiliaria.terrenos.application.port.in.ConsultarVentaUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Venta;
import com.inmobiliaria.terrenos.domain.enums.EstadoVenta;
import com.inmobiliaria.terrenos.domain.repository.VentaRepository;
import com.inmobiliaria.terrenos.interfaces.mapper.VentaMapper;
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
 * Servicio de consultas de ventas (CQRS Query).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VentaQueryService implements ConsultarVentaUseCase {

    private final VentaRepository ventaRepository;
    private final VentaMapper ventaMapper;
    private final VentaResponseEnricher ventaResponseEnricher;
    private final VentaFinanciamientoService ventaFinanciamientoService;
    private final ExecutionContextPort executionContextPort;

    private Long getTenantId() {
        return executionContextPort.requireTenantId();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<VentaResponse> listarVentasPaginado(Pageable pageable) {
        Long tenantId = getTenantId();
        Page<Venta> ventasPage = ventaRepository.findByTenantIdAndDeletedFalse(tenantId, pageable);
        List<VentaResponse> content = ventaResponseEnricher.enriquecerLista(ventaMapper.toResponseList(ventasPage.getContent()));
        return PagedResponse.of(ventasPage, content);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<VentaResponse> listarVentasPorEstadoPaginado(EstadoVenta estado, Pageable pageable) {
        Long tenantId = getTenantId();
        Page<Venta> ventasPage = ventaRepository.findByTenantIdAndEstadoAndDeletedFalse(tenantId, estado, pageable);
        List<VentaResponse> content = ventaResponseEnricher.enriquecerLista(ventaMapper.toResponseList(ventasPage.getContent()));
        return PagedResponse.of(ventasPage, content);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponse> listarVentas() {
        Long tenantId = getTenantId();
        log.debug("Listando ventas para tenant: {}", tenantId);
        return ventaResponseEnricher.enriquecerLista(
                ventaMapper.toResponseList(ventaRepository.findByTenantIdAndDeletedFalse(tenantId)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponse> listarVentasPorEstado(EstadoVenta estado) {
        Long tenantId = getTenantId();
        log.debug("Listando ventas con estado {} para tenant: {}", estado, tenantId);
        return ventaResponseEnricher.enriquecerLista(
                ventaMapper.toResponseList(ventaRepository.findByTenantIdAndEstadoAndDeletedFalse(tenantId, estado)));
    }

    @Override
    @Transactional(readOnly = true)
    public VentaResponse obtenerVenta(Long id) {
        Long tenantId = getTenantId();
        log.debug("Obteniendo venta {} para tenant: {}", id, tenantId);

        Venta venta = ventaRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con id: " + id));

        VentaResponse response = ventaResponseEnricher.enriquecer(ventaMapper.toResponse(venta));
        ventaFinanciamientoService.adjuntarPlanPago(response, tenantId);
        return response;
    }
}
