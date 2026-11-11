package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.venta.CreateVentaRequest;
import com.inmobiliaria.terrenos.application.dto.venta.VentaResponse;
import com.inmobiliaria.terrenos.application.port.in.SincronizarContadoresProyectoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Cliente;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.entity.Venta;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.domain.enums.EstadoVenta;
import com.inmobiliaria.terrenos.domain.repository.ApartadoRepository;
import com.inmobiliaria.terrenos.domain.repository.ClienteRepository;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.domain.repository.VentaRepository;
import com.inmobiliaria.terrenos.infrastructure.context.SpringExecutionContextAdapter;
import com.inmobiliaria.terrenos.infrastructure.tenant.TenantContext;
import com.inmobiliaria.terrenos.interfaces.mapper.VentaMapper;
import com.inmobiliaria.terrenos.shared.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VentaServiceTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private TerrenoRepository terrenoRepository;

    @Mock
    private ApartadoRepository apartadoRepository;

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private VentaMapper ventaMapper;

    @Mock
    private SincronizarContadoresProyectoUseCase proyectoContadorService;

    @Mock
    private VentaFinanciamientoService ventaFinanciamientoService;

    @Mock
    private VentaResponseEnricher ventaResponseEnricher;

    @Spy
    private ExecutionContextPort executionContextPort = new SpringExecutionContextAdapter();

    @InjectMocks
    private VentaService ventaService;

    private final Long tenantId = 1L;
    private Terreno terreno;
    private Venta venta;
    private VentaResponse ventaResponse;

    @BeforeEach
    void setUp() {
        TenantContext.setTenantId(tenantId);

        terreno = Terreno.builder()
                .id(200L)
                .tenantId(tenantId)
                .proyectoId(100L)
                .numeroLote("Lote 01")
                .estado(EstadoTerreno.DISPONIBLE)
                .build();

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
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void crearVenta_TerrenoYaVendido_LanzaExcepcion() {
        terreno.setEstado(EstadoTerreno.VENDIDO);
        CreateVentaRequest request = new CreateVentaRequest();
        request.setTerrenoId(200L);
        request.setClienteId(300L);

        when(terrenoRepository.findByIdAndTenantIdAndDeletedFalse(200L, tenantId)).thenReturn(Optional.of(terreno));
        when(clienteRepository.findByIdAndTenantIdAndDeletedFalse(300L, tenantId))
                .thenReturn(Optional.of(Cliente.builder().id(300L).build()));

        BusinessException exception = assertThrows(BusinessException.class, () -> ventaService.crearVenta(request));
        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertTrue(exception.getMessage().contains("ya ha sido vendido"));
        verify(ventaRepository, never()).save(any());
    }

    @Test
    void crearVenta_Exitoso() {
        CreateVentaRequest request = new CreateVentaRequest();
        request.setTerrenoId(200L);
        request.setClienteId(300L);

        Cliente cliente = Cliente.builder().id(300L).nombre("Carlos").apellido("Ruiz").build();

        when(terrenoRepository.findByIdAndTenantIdAndDeletedFalse(200L, tenantId)).thenReturn(Optional.of(terreno));
        when(clienteRepository.findByIdAndTenantIdAndDeletedFalse(300L, tenantId)).thenReturn(Optional.of(cliente));
        when(ventaMapper.toEntity(request)).thenReturn(venta);
        when(ventaRepository.save(any())).thenReturn(venta);
        when(ventaMapper.toResponse(venta)).thenReturn(ventaResponse);
        VentaResponse resultado = ventaService.crearVenta(request);

        assertNotNull(resultado);
        assertEquals(EstadoTerreno.VENDIDO, terreno.getEstado());
        verify(terrenoRepository, times(1)).save(terreno);
        verify(ventaRepository, times(1)).save(any());
        verify(proyectoContadorService, times(1)).sincronizarContadores(100L);
    }

    @Test
    void eliminarVenta_NoCancelada_LanzaExcepcion() {
        venta.setEstado(EstadoVenta.PENDIENTE);
        when(ventaRepository.findByIdAndTenantIdAndDeletedFalse(50L, tenantId)).thenReturn(Optional.of(venta));

        BusinessException exception = assertThrows(BusinessException.class, () -> ventaService.eliminarVenta(50L));
        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(ventaRepository, never()).save(any());
    }

    @Test
    void eliminarVenta_Cancelada_Exitoso() {
        venta.setEstado(EstadoVenta.CANCELADA);
        when(ventaRepository.findByIdAndTenantIdAndDeletedFalse(50L, tenantId)).thenReturn(Optional.of(venta));

        ventaService.eliminarVenta(50L);

        assertTrue(venta.getDeleted());
        verify(ventaRepository, times(1)).save(venta);
    }
}
