package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.terreno.TerrenoResponse;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.infrastructure.context.SpringExecutionContextAdapter;
import com.inmobiliaria.terrenos.infrastructure.tenant.TenantContext;
import com.inmobiliaria.terrenos.interfaces.mapper.TerrenoMapper;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TerrenoQueryServiceTest {

    @Mock
    private TerrenoRepository terrenoRepository;

    @Mock
    private ProyectoRepository proyectoRepository;

    @Mock
    private TerrenoMapper terrenoMapper;

    @Spy
    private ExecutionContextPort executionContextPort = new SpringExecutionContextAdapter();

    @InjectMocks
    private TerrenoQueryService terrenoQueryService;

    private final Long tenantId = 1L;
    private Terreno terreno;
    private TerrenoResponse terrenoResponse;

    @BeforeEach
    void setUp() {
        TenantContext.setTenantId(tenantId);
        terreno = Terreno.builder()
                .id(400L)
                .tenantId(tenantId)
                .proyectoId(100L)
                .numeroLote("Lote 1")
                .estado(EstadoTerreno.DISPONIBLE)
                .build();

        terrenoResponse = new TerrenoResponse();
        terrenoResponse.setId(400L);
        terrenoResponse.setNumeroLote("Lote 1");
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void obtenerTerreno_Existente_Exitoso() {
        when(terrenoRepository.findByIdAndTenantIdAndDeletedFalse(400L, tenantId))
                .thenReturn(Optional.of(terreno));
        when(terrenoMapper.toResponse(terreno))
                .thenReturn(terrenoResponse);

        TerrenoResponse resultado = terrenoQueryService.obtenerTerreno(400L);

        assertNotNull(resultado);
        assertEquals(400L, resultado.getId());
        verify(terrenoRepository, times(1)).findByIdAndTenantIdAndDeletedFalse(400L, tenantId);
    }

    @Test
    void obtenerTerreno_Inexistente_LanzaExcepcion() {
        when(terrenoRepository.findByIdAndTenantIdAndDeletedFalse(999L, tenantId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> terrenoQueryService.obtenerTerreno(999L));
    }
}
