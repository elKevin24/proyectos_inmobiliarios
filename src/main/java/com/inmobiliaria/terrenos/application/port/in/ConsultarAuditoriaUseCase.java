package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.auditoria.AuditFiltrosRequest;
import com.inmobiliaria.terrenos.application.dto.auditoria.AuditLogCriticaResponse;
import com.inmobiliaria.terrenos.application.dto.auditoria.AuditLogSimpleResponse;

import java.util.List;

/**
 * Puerto de entrada segregado para consultas de auditoría (ISP & DIP).
 */
public interface ConsultarAuditoriaUseCase {

    List<AuditLogSimpleResponse> obtenerLogsSimples(AuditFiltrosRequest filtros);

    List<AuditLogCriticaResponse> obtenerLogsCriticos(AuditFiltrosRequest filtros);

    List<AuditLogCriticaResponse> obtenerHistorialRegistro(String tabla, Long registroId);

    List<AuditLogCriticaResponse> obtenerHistorialCampo(String tabla, Long registroId, String campo);

    List<AuditLogSimpleResponse> obtenerUltimosLogins(Long usuarioId, Integer limit);
}
