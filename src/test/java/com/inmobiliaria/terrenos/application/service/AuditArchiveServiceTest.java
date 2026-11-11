package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.repository.AuditLogArchiveRepository;
import com.inmobiliaria.terrenos.domain.repository.AuditLogCriticaRepository;
import com.inmobiliaria.terrenos.domain.repository.AuditLogSimpleRepository;
import com.inmobiliaria.terrenos.infrastructure.context.SpringExecutionContextAdapter;
import com.inmobiliaria.terrenos.infrastructure.tenant.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditArchiveServiceTest {

    @Mock
    private AuditLogSimpleRepository auditLogSimpleRepository;

    @Mock
    private AuditLogCriticaRepository auditLogCriticaRepository;

    @Mock
    private AuditLogArchiveRepository auditLogArchiveRepository;

    @Spy
    private ExecutionContextPort executionContextPort = new SpringExecutionContextAdapter();

    @InjectMocks
    private AuditArchiveService auditArchiveService;

    private final Long tenantId = 1L;

    @BeforeEach
    void setUp() {
        TenantContext.setTenantId(tenantId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void archivarLogsAntiguos_Exitoso() {
        when(auditLogSimpleRepository.findAntiguos(eq(tenantId), any())).thenReturn(Collections.emptyList());
        when(auditLogCriticaRepository.findAntiguos(eq(tenantId), any())).thenReturn(Collections.emptyList());
        when(auditLogSimpleRepository.deleteAntiguos(eq(tenantId), any())).thenReturn(0);
        when(auditLogCriticaRepository.deleteAntiguos(eq(tenantId), any())).thenReturn(0);

        int archivados = auditArchiveService.archivarLogsAntiguos();

        assertEquals(0, archivados);
    }
}
