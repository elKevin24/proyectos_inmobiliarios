package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.pago.EstadoCuentaResponse;
import com.inmobiliaria.terrenos.application.dto.pago.PlanPagoResponse;
import com.inmobiliaria.terrenos.application.dto.pago.TablaAmortizacionResponse;
import com.inmobiliaria.terrenos.application.port.in.PlanPagoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Amortizacion;
import com.inmobiliaria.terrenos.domain.entity.PlanPago;
import com.inmobiliaria.terrenos.domain.entity.Venta;
import com.inmobiliaria.terrenos.domain.enums.EstadoAmortizacion;
import com.inmobiliaria.terrenos.domain.enums.FrecuenciaPago;
import com.inmobiliaria.terrenos.domain.repository.AmortizacionRepository;
import com.inmobiliaria.terrenos.domain.repository.ClienteRepository;
import com.inmobiliaria.terrenos.domain.repository.PagoRepository;
import com.inmobiliaria.terrenos.domain.repository.PlanPagoRepository;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.domain.repository.VentaRepository;
import com.inmobiliaria.terrenos.infrastructure.context.SpringExecutionContextAdapter;
import com.inmobiliaria.terrenos.infrastructure.tenant.TenantContext;
import com.inmobiliaria.terrenos.interfaces.mapper.AmortizacionMapper;
import com.inmobiliaria.terrenos.interfaces.mapper.PagoMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstadoCuentaServiceTest {

    @Mock
    private PlanPagoUseCase planPagoUseCase;
    @Mock
    private PlanPagoRepository planPagoRepository;
    @Mock
    private AmortizacionRepository amortizacionRepository;
    @Mock
    private PagoRepository pagoRepository;
    @Mock
    private VentaRepository ventaRepository;
    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private TerrenoRepository terrenoRepository;
    @Mock
    private ProyectoRepository proyectoRepository;
    @Mock
    private AmortizacionMapper amortizacionMapper;
    @Mock
    private PagoMapper pagoMapper;

    @Spy
    private ExecutionContextPort executionContextPort = new SpringExecutionContextAdapter();

    @InjectMocks
    private EstadoCuentaService estadoCuentaService;

    private final Long tenantId = 1L;
    private PlanPago planPago;

    @BeforeEach
    void setUp() {
        TenantContext.setTenantId(tenantId);
        planPago = PlanPago.builder()
                .id(100L)
                .tenantId(tenantId)
                .ventaId(200L)
                .montoTotal(BigDecimal.valueOf(150000))
                .enganche(BigDecimal.valueOf(30000))
                .montoFinanciado(BigDecimal.valueOf(120000))
                .tasaInteresAnual(BigDecimal.valueOf(10))
                .numeroPagos(12)
                .frecuenciaPago(FrecuenciaPago.MENSUAL)
                .build();
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void obtenerEstadoCuenta_Exitoso() {
        Amortizacion cuota = Amortizacion.builder()
                .id(1L)
                .tenantId(tenantId)
                .planPagoId(100L)
                .capital(BigDecimal.valueOf(10000))
                .interes(BigDecimal.ZERO)
                .montoCuota(BigDecimal.valueOf(10000))
                .montoPagado(BigDecimal.ZERO)
                .montoPendiente(BigDecimal.valueOf(10000))
                .moraAcumulada(BigDecimal.ZERO)
                .diasAtraso(0)
                .saldoRestante(BigDecimal.valueOf(110000))
                .fechaVencimiento(LocalDate.now().plusMonths(1))
                .estado(EstadoAmortizacion.PENDIENTE)
                .build();

        when(planPagoRepository.findByIdAndTenantIdAndDeletedFalse(100L, tenantId)).thenReturn(Optional.of(planPago));
        when(planPagoUseCase.obtenerPlanPago(100L)).thenReturn(PlanPagoResponse.builder().id(100L).build());
        when(amortizacionRepository.findByPlanPagoId(tenantId, 100L)).thenReturn(List.of(cuota));
        when(pagoRepository.findByPlanPagoId(tenantId, 100L)).thenReturn(List.of());
        when(ventaRepository.findByIdAndTenantIdAndDeletedFalse(200L, tenantId))
                .thenReturn(Optional.of(Venta.builder().id(200L).tenantId(tenantId).build()));
        when(amortizacionMapper.toResponseList(List.of(cuota))).thenReturn(List.of());

        EstadoCuentaResponse response = estadoCuentaService.obtenerEstadoCuenta(100L);

        assertNotNull(response);
        assertEquals(200L, response.getVentaId());
        assertEquals(BigDecimal.valueOf(10000), response.getResumen().getTotalPendiente());
        assertTrue(response.getResumen().getEstaCorriente());
    }

    @Test
    void obtenerTablaAmortizacion_Exitoso() {
        when(planPagoRepository.findByIdAndTenantIdAndDeletedFalse(100L, tenantId)).thenReturn(Optional.of(planPago));
        when(amortizacionRepository.findByPlanPagoId(tenantId, 100L)).thenReturn(List.of());
        when(amortizacionMapper.toResponseList(List.of())).thenReturn(List.of());
        when(ventaRepository.findByIdAndTenantIdAndDeletedFalse(200L, tenantId))
                .thenReturn(Optional.of(Venta.builder().id(200L).tenantId(tenantId).build()));

        TablaAmortizacionResponse tabla = estadoCuentaService.obtenerTablaAmortizacion(100L);

        assertNotNull(tabla);
        assertEquals(100L, tabla.getPlanPagoId());
        assertEquals(12, tabla.getNumeroPagos());
    }
}
