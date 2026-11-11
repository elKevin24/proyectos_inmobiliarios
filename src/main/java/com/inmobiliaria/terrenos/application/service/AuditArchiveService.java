package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.port.in.ArchivarAuditoriaUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.audit.AuditLogArchive;
import com.inmobiliaria.terrenos.domain.entity.audit.AuditLogCritica;
import com.inmobiliaria.terrenos.domain.entity.audit.AuditLogSimple;
import com.inmobiliaria.terrenos.domain.repository.AuditLogArchiveRepository;
import com.inmobiliaria.terrenos.domain.repository.AuditLogCriticaRepository;
import com.inmobiliaria.terrenos.domain.repository.AuditLogSimpleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Servicio dedicado al archivado histórico de logs de auditoría (SRP & DIP).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditArchiveService implements ArchivarAuditoriaUseCase {

    private final AuditLogSimpleRepository auditLogSimpleRepository;
    private final AuditLogCriticaRepository auditLogCriticaRepository;
    private final AuditLogArchiveRepository auditLogArchiveRepository;
    private final ExecutionContextPort executionContextPort;

    @Override
    @Transactional
    public int archivarLogsAntiguos() {
        Long tenantId = executionContextPort.requireTenantId();
        LocalDateTime fechaLimite = LocalDateTime.now().minusYears(1);
        int totalArchivados = 0;

        log.info("Iniciando archivado de logs antiguos para tenant: {}", tenantId);

        List<AuditLogSimple> logsSimples = auditLogSimpleRepository.findAntiguos(tenantId, fechaLimite);
        for (AuditLogSimple logSimple : logsSimples) {
            Map<String, Object> datos = new HashMap<>();
            datos.put("accion", logSimple.getAccion());
            datos.put("descripcion", logSimple.getDescripcion());
            datos.put("usuario_email", logSimple.getUsuarioEmail());
            datos.put("ip_address", logSimple.getIpAddress());
            datos.put("metadata", logSimple.getMetadata());

            AuditLogArchive archive = AuditLogArchive.builder()
                    .tenantId(tenantId)
                    .tipo("SIMPLE")
                    .datos(datos)
                    .fechaOriginal(logSimple.getFecha())
                    .build();

            auditLogArchiveRepository.save(archive);
        }
        totalArchivados += logsSimples.size();

        List<AuditLogCritica> logsCriticos = auditLogCriticaRepository.findAntiguos(tenantId, fechaLimite);
        for (AuditLogCritica logCritica : logsCriticos) {
            Map<String, Object> datos = new HashMap<>();
            datos.put("tabla", logCritica.getTabla());
            datos.put("registro_id", logCritica.getRegistroId());
            datos.put("campo", logCritica.getCampo());
            datos.put("valor_anterior", logCritica.getValorAnterior());
            datos.put("valor_nuevo", logCritica.getValorNuevo());
            datos.put("operacion", logCritica.getOperacion());
            datos.put("usuario_email", logCritica.getUsuarioEmail());
            datos.put("motivo", logCritica.getMotivo());

            AuditLogArchive archive = AuditLogArchive.builder()
                    .tenantId(tenantId)
                    .tipo("CRITICA")
                    .datos(datos)
                    .fechaOriginal(logCritica.getFecha())
                    .build();

            auditLogArchiveRepository.save(archive);
        }
        totalArchivados += logsCriticos.size();

        int deletedSimples = auditLogSimpleRepository.deleteAntiguos(tenantId, fechaLimite);
        int deletedCriticos = auditLogCriticaRepository.deleteAntiguos(tenantId, fechaLimite);

        log.info("Archivado completado: {} logs archivados, {} simples eliminados, {} críticos eliminados",
                totalArchivados, deletedSimples, deletedCriticos);

        return totalArchivados;
    }
}
