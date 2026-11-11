package com.inmobiliaria.terrenos.infrastructure.scheduler;

import com.inmobiliaria.terrenos.application.port.in.ArchivarAuditoriaUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Tenant;
import com.inmobiliaria.terrenos.domain.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Scheduler para archivado automático de logs de auditoría.
 * Depende de {@link ArchivarAuditoriaUseCase} y {@link ExecutionContextPort} (ISP & DIP).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditArchiveScheduler {

    private final ArchivarAuditoriaUseCase archivarAuditoriaUseCase;
    private final TenantRepository tenantRepository;
    private final ExecutionContextPort executionContextPort;

    /**
     * Ejecuta el archivado de logs antiguos cada noche a las 2:00 AM
     */
    @Scheduled(cron = "0 0 2 * * *")
    public void archivarLogsAutomaticamente() {
        log.info("=== Iniciando proceso automático de archivado de logs ===");

        List<Tenant> tenants = tenantRepository.findByActivo(true);
        AtomicInteger totalArchivados = new AtomicInteger();

        for (Tenant tenant : tenants) {
            try {
                executionContextPort.executeWithTenant(tenant.getId(), () -> {
                    int archivados = archivarAuditoriaUseCase.archivarLogsAntiguos();
                    totalArchivados.addAndGet(archivados);
                    log.debug("Tenant {}: {} logs archivados", tenant.getId(), archivados);
                });
            } catch (Exception e) {
                log.error("Error archivando logs para tenant {}: {}", tenant.getId(), e.getMessage());
            }
        }

        log.info("=== Proceso de archivado completado: {} logs archivados en {} tenants ===",
                totalArchivados.get(), tenants.size());
    }
}
