package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.auditoria.AuditFiltrosRequest;
import com.inmobiliaria.terrenos.application.dto.auditoria.AuditLogCriticaResponse;
import com.inmobiliaria.terrenos.application.dto.auditoria.AuditLogSimpleResponse;
import com.inmobiliaria.terrenos.application.port.in.ConsultarAuditoriaUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.audit.AuditLogCritica;
import com.inmobiliaria.terrenos.domain.entity.audit.AuditLogSimple;
import com.inmobiliaria.terrenos.domain.enums.TipoAccionAudit;
import com.inmobiliaria.terrenos.domain.enums.TipoOperacionAudit;
import com.inmobiliaria.terrenos.domain.repository.AuditLogCriticaRepository;
import com.inmobiliaria.terrenos.domain.repository.AuditLogSimpleRepository;
import com.inmobiliaria.terrenos.shared.exception.AuditException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servicio de consulta de bitácoras de auditoría (CQRS Query).
 * Implementa {@link ConsultarAuditoriaUseCase} aplicando SRP e ISP.
 */
@Service
@RequiredArgsConstructor
public class AuditQueryService implements ConsultarAuditoriaUseCase {

    private final AuditLogSimpleRepository auditLogSimpleRepository;
    private final AuditLogCriticaRepository auditLogCriticaRepository;
    private final ExecutionContextPort executionContextPort;

    private Long requireTenantId() {
        return executionContextPort.currentTenantId()
                .orElseThrow(AuditException::tenantNoEncontrado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogSimpleResponse> obtenerLogsSimples(AuditFiltrosRequest filtros) {
        Long tenantId = requireTenantId();
        LocalDateTime fechaInicio = resolveFechaInicio(filtros);
        LocalDateTime fechaFin = resolveFechaFin(filtros);

        List<AuditLogSimple> logs = (filtros.getUsuarioId() != null || filtros.getAccion() != null)
                ? auditLogSimpleRepository.findConFiltros(tenantId, filtros.getUsuarioId(), filtros.getAccion(), fechaInicio, fechaFin)
                : auditLogSimpleRepository.findByRangoFechas(tenantId, fechaInicio, fechaFin);

        if (filtros.getLimit() != null && filtros.getLimit() > 0) {
            logs = logs.stream().limit(filtros.getLimit()).collect(Collectors.toList());
        }

        return logs.stream()
                .map(this::mapToSimpleResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogCriticaResponse> obtenerLogsCriticos(AuditFiltrosRequest filtros) {
        Long tenantId = requireTenantId();
        LocalDateTime fechaInicio = resolveFechaInicio(filtros);
        LocalDateTime fechaFin = resolveFechaFin(filtros);

        List<AuditLogCritica> logs = (filtros.getUsuarioId() != null || filtros.getTabla() != null)
                ? auditLogCriticaRepository.findConFiltros(tenantId, filtros.getUsuarioId(), filtros.getTabla(), fechaInicio, fechaFin)
                : auditLogCriticaRepository.findByRangoFechas(tenantId, fechaInicio, fechaFin);

        if (filtros.getLimit() != null && filtros.getLimit() > 0) {
            logs = logs.stream().limit(filtros.getLimit()).collect(Collectors.toList());
        }

        return logs.stream()
                .map(this::mapToCriticaResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogCriticaResponse> obtenerHistorialRegistro(String tabla, Long registroId) {
        Long tenantId = requireTenantId();
        return auditLogCriticaRepository.findByTablaYRegistro(tenantId, tabla, registroId).stream()
                .map(this::mapToCriticaResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogCriticaResponse> obtenerHistorialCampo(String tabla, Long registroId, String campo) {
        Long tenantId = requireTenantId();
        return auditLogCriticaRepository.findHistorialCampo(tenantId, tabla, registroId, campo).stream()
                .map(this::mapToCriticaResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogSimpleResponse> obtenerUltimosLogins(Long usuarioId, Integer limit) {
        Long tenantId = requireTenantId();
        return auditLogSimpleRepository.findUltimosLogins(tenantId, usuarioId, limit).stream()
                .map(this::mapToSimpleResponse)
                .collect(Collectors.toList());
    }

    private LocalDateTime resolveFechaInicio(AuditFiltrosRequest filtros) {
        return filtros.getFechaInicio() != null
                ? filtros.getFechaInicio().atStartOfDay()
                : LocalDateTime.now().minusMonths(1);
    }

    private LocalDateTime resolveFechaFin(AuditFiltrosRequest filtros) {
        return filtros.getFechaFin() != null
                ? filtros.getFechaFin().atTime(23, 59, 59)
                : LocalDateTime.now();
    }

    private AuditLogSimpleResponse mapToSimpleResponse(AuditLogSimple logEntry) {
        String descripcionAccion = null;
        try {
            descripcionAccion = TipoAccionAudit.valueOf(logEntry.getAccion()).getDescripcion();
        } catch (IllegalArgumentException ignored) {
            // Acción personalizada sin enum mapeado
        }

        return AuditLogSimpleResponse.builder()
                .id(logEntry.getId())
                .tenantId(logEntry.getTenantId())
                .usuarioId(logEntry.getUsuarioId())
                .usuarioEmail(logEntry.getUsuarioEmail())
                .accion(logEntry.getAccion())
                .accionDescripcion(descripcionAccion)
                .descripcion(logEntry.getDescripcion())
                .ipAddress(logEntry.getIpAddress())
                .userAgent(logEntry.getUserAgent())
                .metadata(logEntry.getMetadata())
                .fecha(logEntry.getFecha())
                .build();
    }

    private AuditLogCriticaResponse mapToCriticaResponse(AuditLogCritica logEntry) {
        String descripcionOperacion = null;
        try {
            descripcionOperacion = TipoOperacionAudit.valueOf(logEntry.getOperacion()).getDescripcion();
        } catch (IllegalArgumentException ignored) {
            // Operación personalizada sin enum mapeado
        }

        return AuditLogCriticaResponse.builder()
                .id(logEntry.getId())
                .tenantId(logEntry.getTenantId())
                .usuarioId(logEntry.getUsuarioId())
                .usuarioEmail(logEntry.getUsuarioEmail())
                .tabla(logEntry.getTabla())
                .registroId(logEntry.getRegistroId())
                .campo(logEntry.getCampo())
                .valorAnterior(logEntry.getValorAnterior())
                .valorNuevo(logEntry.getValorNuevo())
                .operacion(logEntry.getOperacion())
                .operacionDescripcion(descripcionOperacion)
                .motivo(logEntry.getMotivo())
                .ipAddress(logEntry.getIpAddress())
                .fecha(logEntry.getFecha())
                .build();
    }
}
