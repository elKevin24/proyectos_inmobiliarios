package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.VisualConfigDto;
import com.inmobiliaria.terrenos.application.mapper.VisualConfigMapper;
import com.inmobiliaria.terrenos.application.port.in.VisualConfigUseCase;
import com.inmobiliaria.terrenos.application.port.out.VisualConfigRepositoryPort;
import com.inmobiliaria.terrenos.domain.entity.VisualConfig;
import com.inmobiliaria.terrenos.infrastructure.config.VisualConfigValidator;
import com.inmobiliaria.terrenos.infrastructure.context.SpringExecutionContextAdapter;
import com.inmobiliaria.terrenos.shared.exception.BusinessException;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VisualConfigServiceTest {

    private static final Long TENANT_ID = 1L;

    @Mock
    private VisualConfigRepositoryPort repositoryPort;

    @Mock
    private VisualConfigMapper mapper;

    @Mock
    private SpringExecutionContextAdapter executionContext;

    @Mock
    private VisualConfigValidator validator;

    private VisualConfigService service;

    @BeforeEach
    void setUp() {
        service = new VisualConfigService(repositoryPort, mapper, executionContext, validator);
        lenient().when(executionContext.requireTenantId()).thenReturn(TENANT_ID);
        lenient().when(executionContext.currentUsernameOrDefault(anyString())).thenReturn("admin@test.com");
    }

    private VisualConfigDto dtoPipeline() {
        return VisualConfigDto.builder()
                .configType("PIPELINE")
                .configKey("default")
                .configJson(Map.of("stages", List.of()))
                .build();
    }

    @Test
    void upsert_creaNuevaVersionYDesactivaAnterior() {
        when(validator.validate(anyString(), any())).thenReturn(
                new VisualConfigUseCase.ValidationResult(true, List.of(), List.of()));
        when(repositoryPort.findMaxVersion(TENANT_ID, "PIPELINE", "default")).thenReturn(2);

        VisualConfig entity = VisualConfig.builder().configType("PIPELINE").configKey("default").build();
        when(mapper.toEntity(any(VisualConfigDto.class))).thenReturn(entity);
        when(repositoryPort.save(any(VisualConfig.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toDto(any(VisualConfig.class))).thenReturn(dtoPipeline());

        service.upsertConfig(dtoPipeline());

        verify(repositoryPort).deactivatePreviousVersions(TENANT_ID, "PIPELINE", "default");
        ArgumentCaptor<VisualConfig> captor = ArgumentCaptor.forClass(VisualConfig.class);
        verify(repositoryPort).save(captor.capture());
        assertEquals(3, captor.getValue().getVersion());
        assertEquals(TENANT_ID, captor.getValue().getTenantId());
        assertTrue(captor.getValue().getIsActive());
        assertEquals("admin@test.com", captor.getValue().getCreatedBy());
    }

    @Test
    void upsert_invalida_lanzaBusinessExceptionYNoGuarda() {
        when(validator.validate(anyString(), any())).thenReturn(
                new VisualConfigUseCase.ValidationResult(false, List.of("Pipeline inválido"), List.of()));

        assertThrows(BusinessException.class, () -> service.upsertConfig(dtoPipeline()));
        verify(repositoryPort, never()).save(any());
    }

    @Test
    void getActiveConfig_noExiste_lanzaNotFound() {
        when(repositoryPort.findActiveByTenantIdAndConfigTypeAndConfigKey(TENANT_ID, "PIPELINE", "default"))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.getActiveConfig("PIPELINE", "default"));
    }
}
