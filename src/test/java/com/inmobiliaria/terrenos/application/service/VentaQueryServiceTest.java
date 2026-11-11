package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.venta.VentaResponse;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Venta;
import com.inmobiliaria.terrenos.domain.enums.EstadoVenta;
import com.inmobiliaria.terrenos.domain.repository.VentaRepository;
import com.inmobiliaria.terrenos.infrastructure.context.SpringExecutionContextAdapter;
import com.inmobiliaria.terrenos.infrastructure.tenant.TenantContext;
import com.inmobiliaria.terrenos.interfaces.mapper.VentaMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VentaQueryServiceTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private VentaMapper ventaMapper;

    @Mock
    private VentaResponseEnricher ventaResponseEnricher;

    @Mock
    private VentaFinanciamientoService ventaFinanciamientoService;

    @Spy
    private ExecutionContextPort executionContextPort = new SpringExecutionContextAdapter();

    @InjectMocks
    private VentaQueryService ventaQueryService;

    private final Long tenantId = 1L;
    private Venta venta;
    private VentaResponse ventaResponse;

    @BeforeEach
    void setUp() {
        TenantContext.setTenantId(tenantId);
        venta = Venta.builder()
                .id(50L)
                .tenantId(tenantId)
                .terrenoId(200L)
                .estado(EstadoVenta.PENDIENTE)
                .precioTotal(new BigDecimal("100000"))
                .build();
        ventaResponse = new VentaResponse();
        ventaResponse.setId(50L);

        lenient().when(ventaResponseEnricher.enriquecer(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(ventaResponseEnricher.enriquecerLista(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void listarVentas_Exitoso() {
        when(ventaRepository.findByTenantIdAndDeletedFalse(tenantId)).thenReturn(List.of(venta));
        when(ventaMapper.toResponseList(any())).thenReturn(List.of(ventaResponse));

        List<VentaResponse> resultado = ventaQueryService.listarVentas();

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        verify(ventaRepository, times(1)).findByTenantIdAndDeletedFalse(tenantId);
    }

    @Test
    void obtenerVenta_Existente_RetornaVenta() {
        when(ventaRepository.findByIdAndTenantIdAndDeletedFalse(50L, tenantId)).thenReturn(Optional.of(venta));
        when(ventaMapper.toResponse(venta)).thenReturn(ventaResponse);

        VentaResponse resultado = ventaQueryService.obtenerVenta(50L);

        assertNotNull(resultado);
        assertEquals(50L, resultado.getId());
    }
}
