package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.proyecto.ProyectoResponse;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Proyecto;
import com.inmobiliaria.terrenos.domain.enums.EstadoProyecto;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.infrastructure.context.SpringExecutionContextAdapter;
import com.inmobiliaria.terrenos.infrastructure.tenant.TenantContext;
import com.inmobiliaria.terrenos.interfaces.mapper.ProyectoMapper;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProyectoQueryServiceTest {

    @Mock
    private ProyectoRepository proyectoRepository;

    @Mock
    private ProyectoMapper proyectoMapper;

    @Spy
    private ExecutionContextPort executionContextPort = new SpringExecutionContextAdapter();

    @InjectMocks
    private ProyectoQueryService proyectoQueryService;

    private final Long tenantId = 1L;
    private Proyecto proyecto;
    private ProyectoResponse proyectoResponse;

    @BeforeEach
    void setUp() {
        TenantContext.setTenantId(tenantId);
        proyecto = Proyecto.builder()
                .id(100L)
                .tenantId(tenantId)
                .nombre("Proyecto Residencial")
                .estadoProyecto(EstadoProyecto.PLANIFICACION)
                .build();

        proyectoResponse = new ProyectoResponse();
        proyectoResponse.setId(100L);
        proyectoResponse.setNombre("Proyecto Residencial");
        proyectoResponse.setEstadoProyecto(EstadoProyecto.PLANIFICACION);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void listarProyectos_Exitoso() {
        when(proyectoRepository.findByTenantIdAndDeletedFalse(tenantId))
                .thenReturn(List.of(proyecto));
        when(proyectoMapper.toResponseList(any()))
                .thenReturn(List.of(proyectoResponse));

        List<ProyectoResponse> resultado = proyectoQueryService.listarProyectos();

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals("Proyecto Residencial", resultado.get(0).getNombre());
        verify(proyectoRepository, times(1)).findByTenantIdAndDeletedFalse(tenantId);
    }

    @Test
    void obtenerProyecto_Existente_Exitoso() {
        when(proyectoRepository.findByIdAndTenantIdAndDeletedFalse(100L, tenantId))
                .thenReturn(Optional.of(proyecto));
        when(proyectoMapper.toResponse(proyecto))
                .thenReturn(proyectoResponse);

        ProyectoResponse resultado = proyectoQueryService.obtenerProyecto(100L);

        assertNotNull(resultado);
        assertEquals(100L, resultado.getId());
        verify(proyectoRepository, times(1)).findByIdAndTenantIdAndDeletedFalse(100L, tenantId);
    }

    @Test
    void obtenerProyecto_Inexistente_LanzaExcepcion() {
        when(proyectoRepository.findByIdAndTenantIdAndDeletedFalse(999L, tenantId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> proyectoQueryService.obtenerProyecto(999L));
    }
}
