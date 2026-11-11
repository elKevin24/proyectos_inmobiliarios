package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.pago.CreatePlanPagoRequest;
import com.inmobiliaria.terrenos.application.dto.pago.PlanPagoResponse;
import com.inmobiliaria.terrenos.application.dto.pago.UpdatePlanPagoRequest;
import com.inmobiliaria.terrenos.application.port.in.PlanPagoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Amortizacion;
import com.inmobiliaria.terrenos.domain.entity.Pago;
import com.inmobiliaria.terrenos.domain.entity.PlanPago;
import com.inmobiliaria.terrenos.domain.entity.Venta;
import com.inmobiliaria.terrenos.domain.enums.EstadoAmortizacion;
import com.inmobiliaria.terrenos.domain.enums.EstadoPago;
import com.inmobiliaria.terrenos.domain.enums.FrecuenciaPago;
import com.inmobiliaria.terrenos.domain.repository.AmortizacionRepository;
import com.inmobiliaria.terrenos.domain.repository.PagoRepository;
import com.inmobiliaria.terrenos.domain.repository.PlanPagoRepository;
import com.inmobiliaria.terrenos.domain.repository.VentaRepository;
import com.inmobiliaria.terrenos.domain.service.amortizacion.AmortizacionCalculatorStrategy;
import com.inmobiliaria.terrenos.interfaces.mapper.PlanPagoMapper;
import com.inmobiliaria.terrenos.shared.exception.BusinessException;
import com.inmobiliaria.terrenos.shared.exception.PagoException;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servicio de aplicación dedicado al ciclo de vida de Planes de Pago y generación
 * de amortizaciones delegada vía Strategy Pattern (SRP, OCP, DIP).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PlanPagoService implements PlanPagoUseCase {

    private final PlanPagoRepository planPagoRepository;
    private final AmortizacionRepository amortizacionRepository;
    private final PagoRepository pagoRepository;
    private final VentaRepository ventaRepository;
    private final PlanPagoMapper planPagoMapper;
    private final List<AmortizacionCalculatorStrategy> amortizacionStrategies;
    private final ExecutionContextPort executionContextPort;

    @Override
    @Transactional
    public PlanPagoResponse crearPlanPago(CreatePlanPagoRequest request) {
        Long tenantId = executionContextPort.requireTenantId();
        log.info("Creando plan de pago para venta: {}", request.getVentaId());

        Venta venta = ventaRepository.findByIdAndTenantIdAndDeletedFalse(request.getVentaId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada"));

        if (planPagoRepository.existePlanParaVenta(tenantId, request.getVentaId())) {
            throw PagoException.planDuplicado(request.getVentaId());
        }

        String currentUser = executionContextPort.currentUsernameOrDefault("SYSTEM");

        PlanPago planPago = planPagoMapper.toEntity(request);
        planPago.setTenantId(tenantId);
        planPago.setClienteId(venta.getClienteId());
        planPago.setCreatedBy(currentUser);
        planPago.setUpdatedBy(currentUser);
        planPago.setFechaUltimoPago(calcularFechaUltimoPago(
                request.getFechaPrimerPago(),
                request.getNumeroPagos(),
                request.getFrecuenciaPago()
        ));

        PlanPago planPagoGuardado = planPagoRepository.save(planPago);
        log.info("Plan de pago creado con ID: {}", planPagoGuardado.getId());

        generarAmortizaciones(planPagoGuardado);

        return convertirAPlanPagoResponse(planPagoGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public PlanPagoResponse obtenerPlanPago(Long id) {
        Long tenantId = executionContextPort.requireTenantId();
        PlanPago planPago = planPagoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de pago no encontrado"));
        return convertirAPlanPagoResponse(planPago);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanPagoResponse> listarPlanesPago() {
        Long tenantId = executionContextPort.requireTenantId();
        return planPagoRepository.findByTenantIdAndDeletedFalse(tenantId).stream()
                .map(this::convertirAPlanPagoResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void eliminarPlanPago(Long id) {
        Long tenantId = executionContextPort.requireTenantId();
        PlanPago planPago = planPagoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de pago no encontrado"));

        List<Pago> pagos = pagoRepository.findByPlanPagoId(tenantId, planPago.getId());
        boolean tienePagosAplicados = pagos.stream()
                .anyMatch(p -> p.getEstado() == EstadoPago.APLICADO);

        if (tienePagosAplicados) {
            throw new PagoException("No se puede eliminar un plan de pago con pagos aplicados",
                    "PLAN_PAGO_CON_PAGOS", HttpStatus.CONFLICT);
        }

        amortizacionRepository.findByPlanPagoId(tenantId, planPago.getId())
                .forEach(a -> {
                    a.softDelete();
                    amortizacionRepository.save(a);
                });

        pagos.forEach(p -> {
            p.softDelete();
            pagoRepository.save(p);
        });

        planPago.softDelete();
        planPago.setUpdatedBy(executionContextPort.currentUsernameOrDefault("SYSTEM"));
        planPagoRepository.save(planPago);
        log.info("Plan de pago eliminado lógicamente: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public PlanPagoResponse obtenerPlanPagoPorVenta(Long ventaId) {
        Long tenantId = executionContextPort.requireTenantId();
        PlanPago planPago = planPagoRepository.findByTenantIdAndVentaIdAndDeletedFalse(tenantId, ventaId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró plan de pago para esta venta"));
        return convertirAPlanPagoResponse(planPago);
    }

    @Override
    @Transactional
    public PlanPagoResponse actualizarPlanPago(Long id, UpdatePlanPagoRequest request) {
        Long tenantId = executionContextPort.requireTenantId();
        PlanPago planPago = planPagoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de pago no encontrado"));

        planPagoMapper.updateEntityFromRequest(request, planPago);
        planPago.setUpdatedBy(executionContextPort.currentUsernameOrDefault("SYSTEM"));

        PlanPago actualizado = planPagoRepository.save(planPago);
        log.info("Plan de pago actualizado: {}", id);

        return convertirAPlanPagoResponse(actualizado);
    }

    private void generarAmortizaciones(PlanPago planPago) {
        log.info("Generando amortizaciones para plan de pago: {}", planPago.getId());

        AmortizacionCalculatorStrategy strategy = amortizacionStrategies.stream()
                .filter(s -> s.supports(planPago))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "No se encontró estrategia de amortización compatible",
                        HttpStatus.INTERNAL_SERVER_ERROR));

        List<Amortizacion> amortizaciones = strategy.generarTabla(planPago);
        amortizacionRepository.saveAll(amortizaciones);
        log.info("Generadas {} amortizaciones", amortizaciones.size());
    }

    private LocalDate calcularFechaUltimoPago(LocalDate fechaPrimerPago, Integer numeroPagos, FrecuenciaPago frecuencia) {
        return fechaPrimerPago.plusDays((long) (numeroPagos - 1) * frecuencia.getDias());
    }

    private PlanPagoResponse convertirAPlanPagoResponse(PlanPago planPago) {
        PlanPagoResponse response = planPagoMapper.toResponse(planPago);

        Long tenantId = planPago.getTenantId();
        Long planPagoId = planPago.getId();

        response.setTotalAmortizaciones(amortizacionRepository.contarByPlanPagoId(tenantId, planPagoId).intValue());
        response.setAmortizacionesPagadas(amortizacionRepository.contarByEstado(tenantId, planPagoId, EstadoAmortizacion.PAGADO).intValue());
        response.setAmortizacionesPendientes(amortizacionRepository.contarByEstado(tenantId, planPagoId, EstadoAmortizacion.PENDIENTE).intValue());
        response.setAmortizacionesVencidas(amortizacionRepository.contarByEstado(tenantId, planPagoId, EstadoAmortizacion.VENCIDO).intValue());
        response.setTotalPagado(amortizacionRepository.sumarTotalPagado(tenantId, planPagoId));
        response.setTotalPendiente(amortizacionRepository.sumarTotalPendiente(tenantId, planPagoId));

        BigDecimal totalPagado = response.getTotalPagado();
        BigDecimal montoFinanciado = planPago.getMontoFinanciado();
        if (montoFinanciado != null && montoFinanciado.compareTo(BigDecimal.ZERO) > 0 && totalPagado != null) {
            BigDecimal porcentaje = totalPagado.multiply(new BigDecimal("100"))
                    .divide(montoFinanciado, 2, RoundingMode.HALF_UP);
            response.setPorcentajeAvance(porcentaje);
        } else {
            response.setPorcentajeAvance(BigDecimal.ZERO);
        }

        return response;
    }
}
