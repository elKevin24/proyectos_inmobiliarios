package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.audit.AuditLogCritica;
import com.inmobiliaria.terrenos.domain.entity.audit.AuditLogSimple;
import com.inmobiliaria.terrenos.domain.enums.TipoAccionAudit;
import com.inmobiliaria.terrenos.domain.enums.TipoOperacionAudit;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditLogSimpleRepository auditLogSimpleRepository;

    @Mock
    private AuditLogCriticaRepository auditLogCriticaRepository;

    @Spy
    private ExecutionContextPort executionContextPort = new SpringExecutionContextAdapter();

    @InjectMocks
    private AuditService auditService;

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
    void registrarAccionSimple_Exitoso() {
        auditService.registrarAccionSimple(TipoAccionAudit.LOGIN, "Acceso al sistema", null);

        verify(auditLogSimpleRepository, times(1)).save(any(AuditLogSimple.class));
    }

    @Test
    void registrarCambioCritico_SinCambio_NoGuarda() {
        auditService.registrarCambioCritico("proyectos", 100L, "nombre", "MismoNombre", "MismoNombre", TipoOperacionAudit.UPDATE, "Ninguno");

        verify(auditLogCriticaRepository, never()).save(any());
    }

    @Test
    void registrarCambioCritico_ConCambio_Guarda() {
        auditService.registrarCambioCritico("proyectos", 100L, "nombre", "NombreViejo", "NombreNuevo", TipoOperacionAudit.UPDATE, "Actualización");

        verify(auditLogCriticaRepository, times(1)).save(any(AuditLogCritica.class));
    }
}
