package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.terreno.CreateTerrenoRequest;
import com.inmobiliaria.terrenos.application.dto.terreno.TerrenoResponse;
import com.inmobiliaria.terrenos.application.dto.terreno.UpdateTerrenoRequest;
import com.inmobiliaria.terrenos.application.port.in.GestionarTerrenoUseCase;
import com.inmobiliaria.terrenos.application.port.in.SincronizarContadoresProyectoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Proyecto;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.interfaces.mapper.TerrenoMapper;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import com.inmobiliaria.terrenos.shared.exception.TerrenoException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Servicio de gestión (comandos) de terrenos/lotes (CQRS Command).
 *
 * @author Kevin
 * @version 2.1.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TerrenoService implements GestionarTerrenoUseCase {

    private final TerrenoRepository terrenoRepository;
    private final ProyectoRepository proyectoRepository;
    private final TerrenoMapper terrenoMapper;
    private final SincronizarContadoresProyectoUseCase proyectoContadorService;
    private final ExecutionContextPort executionContextPort;

    private Long getTenantId() {
        return executionContextPort.requireTenantId();
    }

    /**
     * Crea un nuevo terreno
     */
    @Transactional
    public TerrenoResponse crearTerreno(CreateTerrenoRequest request) {
        Long tenantId = getTenantId();
        log.info("Creando terreno '{}' para tenant: {}", request.getNumeroLote(), tenantId);

        // Validar que el proyecto existe y pertenece al tenant
        Proyecto proyecto = proyectoRepository.findByIdAndTenantIdAndDeletedFalse(request.getProyectoId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto no encontrado con id: " + request.getProyectoId()));

        // Validar que no exista un terreno con el mismo número de lote en el proyecto
        if (terrenoRepository.existsByTenantIdAndProyectoIdAndNumeroLoteIgnoreCaseAndDeletedFalse(
                tenantId, request.getProyectoId(), request.getNumeroLote())) {
            throw TerrenoException.loteDuplicado(request.getNumeroLote());
        }

        // Convertir DTO a entidad
        Terreno terreno = terrenoMapper.toEntity(request);
        terreno.setTenantId(tenantId);

        // Establecer estado por defecto
        if (terreno.getEstado() == null) {
            terreno.setEstado(EstadoTerreno.DISPONIBLE);
        }

        // Calcular precio base si no se proporcionó
        if (terreno.getPrecioBase() == null) {
            if (terreno.getArea() != null && proyecto.getPrecioBase() != null) {
                terreno.setPrecioBase(terreno.getArea().multiply(proyecto.getPrecioBase()));
            } else {
                terreno.setPrecioBase(BigDecimal.ZERO);
            }
        }

        // Calcular precio final si no se proporcionó
        if (terreno.getPrecioFinal() == null) {
            terreno.calcularPrecioFinal();
        }

        // Asegurar formato JSON válido en caracteristicas de forma defensiva
        if (terreno.getCaracteristicas() != null) {
            terreno.setCaracteristicas(Terreno.normalizeJson(terreno.getCaracteristicas()));
        }

        // Guardar terreno
        Terreno terrenoGuardado = terrenoRepository.save(terreno);

        // Actualizar contadores del proyecto
        proyectoContadorService.sincronizarContadores(proyecto);

        log.info("Terreno creado con id: {}", terrenoGuardado.getId());
        return terrenoMapper.toResponse(terrenoGuardado);
    }

    /**
     * Actualiza un terreno existente
     */
    @Transactional
    public TerrenoResponse actualizarTerreno(Long id, UpdateTerrenoRequest request) {
        Long tenantId = getTenantId();
        log.info("Actualizando terreno {} para tenant: {}", id, tenantId);

        // Buscar terreno existente
        Terreno terreno = terrenoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Terreno no encontrado con id: " + id));

        // Validar número de lote único si se está actualizando
        if (request.getNumeroLote() != null && !request.getNumeroLote().isBlank()) {
            if (terrenoRepository.existsByNumeroLoteExcludingId(
                    tenantId, terreno.getProyectoId(), request.getNumeroLote(), id)) {
                throw TerrenoException.loteDuplicado(request.getNumeroLote());
            }
        }

        // Actualizar campos no nulos
        terrenoMapper.updateEntityFromRequest(request, terreno);

        // Recalcular precio final si cambió algún componente del precio
        if (request.getPrecioBase() != null || request.getPrecioAjuste() != null
                || request.getPrecioMultiplicador() != null) {
            terreno.calcularPrecioFinal();
        }

        // Asegurar formato JSON válido en caracteristicas de forma defensiva
        if (terreno.getCaracteristicas() != null) {
            terreno.setCaracteristicas(Terreno.normalizeJson(terreno.getCaracteristicas()));
        }

        // Guardar cambios
        Terreno terrenoActualizado = terrenoRepository.save(terreno);
        log.info("Terreno {} actualizado exitosamente", id);

        return terrenoMapper.toResponse(terrenoActualizado);
    }

    /**
     * Elimina un terreno (soft delete)
     */
    @Override
    @Transactional
    public void eliminarTerreno(Long id) {
        eliminarTerreno(id, false);
    }

    /**
     * Elimina un terreno (soft delete) con opción de forzar si está disponible
     */
    @Override
    @Transactional
    public void eliminarTerreno(Long id, boolean force) {
        Long tenantId = getTenantId();
        log.info("Eliminando terreno {} para tenant: {} (force={})", id, tenantId, force);

        Terreno terreno = terrenoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Terreno no encontrado con id: " + id));

        terreno.validarEliminacion(force);
        terreno.softDelete();
        terrenoRepository.save(terreno);

        proyectoContadorService.sincronizarContadores(terreno.getProyectoId());

        log.info("Terreno {} eliminado exitosamente", id);
    }

    /**
     * Cambia el estado de un terreno
     */
    @Override
    @Transactional
    public TerrenoResponse cambiarEstado(Long id, EstadoTerreno nuevoEstado) {
        Long tenantId = getTenantId();
        log.info("Cambiando estado del terreno {} a {} para tenant: {}", id, nuevoEstado, tenantId);

        Terreno terreno = terrenoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Terreno no encontrado con id: " + id));

        EstadoTerreno estadoAnterior = terreno.cambiarEstadoValidado(nuevoEstado);
        Terreno terrenoActualizado = terrenoRepository.save(terreno);

        proyectoContadorService.sincronizarContadores(terreno.getProyectoId());

        log.info("Estado del terreno {} cambiado de {} a {}", id, estadoAnterior, nuevoEstado);
        return terrenoMapper.toResponse(terrenoActualizado);
    }
}
