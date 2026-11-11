package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.auditoria.AuditFiltrosRequest;
import com.inmobiliaria.terrenos.application.dto.auditoria.AuditLogCriticaResponse;
import com.inmobiliaria.terrenos.application.dto.auditoria.AuditLogSimpleResponse;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditQueryServiceTest {

    @Mock
    private AuditLogSimpleRepository auditLogSimpleRepository;

    @Mock
    private AuditLogCriticaRepository auditLogCriticaRepository;

    @Spy
    private ExecutionContextPort executionContextPort = new SpringExecutionContextAdapter();

    @InjectMocks
    private AuditQueryService auditQueryService;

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
    void obtenerLogsSimples_Exitoso() {
        AuditLogSimple logSimple = AuditLogSimple.builder()
                .id(1L)
                .tenantId(tenantId)
                .usuarioEmail("admin@test.com")
                .tipoAccion(TipoAccionAudit.LOGIN)
                .accion(TipoAccionAudit.LOGIN.name())
                .descripcion("Login")
                .fecha(LocalDateTime.now())
                .build();

        when(auditLogSimpleRepository.findByRangoFechas(eq(tenantId), any(), any()))
                .thenReturn(List.of(logSimple));

        AuditFiltrosRequest request = new AuditFiltrosRequest();
        List<AuditLogSimpleResponse> resultado = auditQueryService.obtenerLogsSimples(request);

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals("admin@test.com", resultado.get(0).getUsuarioEmail());
    }

    @Test
    void obtenerHistorialRegistro_Exitoso() {
        AuditLogCritica logCritica = AuditLogCritica.builder()
                .id(1L)
                .tenantId(tenantId)
                .tabla("terrenos")
                .registroId(200L)
                .campo("precio")
                .valorAnterior("100000")
                .valorNuevo("120000")
                .tipoOperacion(TipoOperacionAudit.UPDATE)
                .operacion(TipoOperacionAudit.UPDATE.name())
                .fecha(LocalDateTime.now())
                .build();

        when(auditLogCriticaRepository.findByTablaYRegistro(tenantId, "terrenos", 200L))
                .thenReturn(List.of(logCritica));

        List<AuditLogCriticaResponse> resultado = auditQueryService.obtenerHistorialRegistro("terrenos", 200L);

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals("100000", resultado.get(0).getValorAnterior());
    }
}
