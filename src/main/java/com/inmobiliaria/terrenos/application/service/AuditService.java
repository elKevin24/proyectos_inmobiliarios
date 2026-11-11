package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.port.in.RegistrarAuditoriaUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.audit.AuditLogCritica;
import com.inmobiliaria.terrenos.domain.entity.audit.AuditLogSimple;
import com.inmobiliaria.terrenos.domain.enums.TipoAccionAudit;
import com.inmobiliaria.terrenos.domain.enums.TipoOperacionAudit;
import com.inmobiliaria.terrenos.domain.repository.AuditLogCriticaRepository;
import com.inmobiliaria.terrenos.domain.repository.AuditLogSimpleRepository;
import com.inmobiliaria.terrenos.shared.exception.AuditException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * Servicio de registro de auditoría (CQRS Command).
 * Implementa {@link RegistrarAuditoriaUseCase} (SRP e ISP) y delega consultas a {@link AuditQueryService}.
 * Desacoplado de Servlet/Security/ThreadLocal mediante {@link ExecutionContextPort} (DIP).
 *
 * @author Kevin
 * @version 2.1.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService implements RegistrarAuditoriaUseCase {

    private final AuditLogSimpleRepository auditLogSimpleRepository;
    private final AuditLogCriticaRepository auditLogCriticaRepository;
    private final ExecutionContextPort executionContextPort;

    private Long requireTenantId() {
        return executionContextPort.currentTenantId()
                .orElseThrow(AuditException::tenantNoEncontrado);
    }

    // ==================== AUDITORÍA SIMPLE ====================

    @Override
    @Transactional
    public void registrarAccionSimple(TipoAccionAudit tipoAccion, String descripcion, Map<String, Object> metadata) {
        Long tenantId = requireTenantId();
        String usuarioEmail = executionContextPort.currentUsernameOrDefault("SYSTEM");

        AuditLogSimple auditLog = AuditLogSimple.builder()
                .tenantId(tenantId)
                .usuarioEmail(usuarioEmail)
                .tipoAccion(tipoAccion)
                .descripcion(descripcion)
                .ipAddress(executionContextPort.clientIpAddress().orElse(null))
                .userAgent(executionContextPort.userAgent().orElse(null))
                .metadata(metadata)
                .build();

        auditLogSimpleRepository.save(auditLog);
        log.debug("Auditoría simple registrada: {}", tipoAccion);
    }

    @Override
    @Transactional
    public void registrarLogin(String usuarioEmail, Long usuarioId) {
        Long tenantId = requireTenantId();

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("usuario_id", usuarioId);
        metadata.put("success", true);

        AuditLogSimple logEntry = AuditLogSimple.builder()
                .tenantId(tenantId)
                .usuarioId(usuarioId)
                .usuarioEmail(usuarioEmail)
                .tipoAccion(TipoAccionAudit.LOGIN)
                .descripcion("Inicio de sesión exitoso")
                .ipAddress(executionContextPort.clientIpAddress().orElse(null))
                .userAgent(executionContextPort.userAgent().orElse(null))
                .metadata(metadata)
                .build();

        auditLogSimpleRepository.save(logEntry);
    }

    @Override
    @Transactional
    public void registrarLoginFallido(String usuarioEmail, String motivo) {
        try {
            Long tenantId = executionContextPort.currentTenantId().orElse(null);
            if (tenantId == null) {
                return;
            }

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("motivo", motivo);
            metadata.put("success", false);

            AuditLogSimple logEntry = AuditLogSimple.builder()
                    .tenantId(tenantId)
                    .usuarioEmail(usuarioEmail)
                    .tipoAccion(TipoAccionAudit.LOGIN_FAILED)
                    .descripcion("Intento de inicio de sesión fallido: " + motivo)
                    .ipAddress(executionContextPort.clientIpAddress().orElse(null))
                    .userAgent(executionContextPort.userAgent().orElse(null))
                    .metadata(metadata)
                    .build();

            auditLogSimpleRepository.save(logEntry);
        } catch (Exception e) {
            log.error("Error al registrar login fallido: {}", e.getMessage());
        }
    }

    @Override
    @Transactional
    public void registrarLogout() {
        Long tenantId = requireTenantId();
        String usuarioEmail = executionContextPort.currentUsernameOrDefault("SYSTEM");

        AuditLogSimple auditLog = AuditLogSimple.builder()
                .tenantId(tenantId)
                .usuarioEmail(usuarioEmail)
                .tipoAccion(TipoAccionAudit.LOGOUT)
                .descripcion("Cierre de sesión")
                .ipAddress(executionContextPort.clientIpAddress().orElse(null))
                .userAgent(executionContextPort.userAgent().orElse(null))
                .build();

        auditLogSimpleRepository.save(auditLog);
    }

    // ==================== AUDITORÍA CRÍTICA ====================

    @Override
    @Transactional
    public void registrarCambioCritico(String tabla, Long registroId, String campo,
                                       String valorAnterior, String valorNuevo,
                                       TipoOperacionAudit operacion, String motivo) {
        Long tenantId = requireTenantId();
        String usuarioEmail = executionContextPort.currentUsernameOrDefault("SYSTEM");

        AuditLogCritica criticaLog = AuditLogCritica.builder()
                .tenantId(tenantId)
                .usuarioEmail(usuarioEmail)
                .tabla(tabla)
                .registroId(registroId)
                .campo(campo)
                .valorAnterior(valorAnterior)
                .valorNuevo(valorNuevo)
                .tipoOperacion(operacion)
                .motivo(motivo)
                .ipAddress(executionContextPort.clientIpAddress().orElse(null))
                .build();

        if (criticaLog.hasChange()) {
            auditLogCriticaRepository.save(criticaLog);
            log.debug("Auditoría crítica registrada: {} - {} #{}", tabla, campo, registroId);
        }
    }

    @Override
    @Transactional
    public void registrarCambiosMultiples(String tabla, Long registroId,
                                          Map<String, String[]> cambios,
                                          TipoOperacionAudit operacion, String motivo) {
        for (Map.Entry<String, String[]> entry : cambios.entrySet()) {
            String campo = entry.getKey();
            String[] valores = entry.getValue();

            if (valores.length == 2) {
                registrarCambioCritico(tabla, registroId, campo, valores[0], valores[1], operacion, motivo);
            }
        }
    }
}
