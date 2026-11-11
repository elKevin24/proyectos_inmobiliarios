package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.pago.CreatePagoRequest;
import com.inmobiliaria.terrenos.application.dto.pago.PagoResponse;
import com.inmobiliaria.terrenos.application.port.in.PagoApplicationUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Amortizacion;
import com.inmobiliaria.terrenos.domain.entity.Pago;
import com.inmobiliaria.terrenos.domain.entity.PlanPago;
import com.inmobiliaria.terrenos.domain.enums.EstadoAmortizacion;
import com.inmobiliaria.terrenos.domain.enums.EstadoPago;
import com.inmobiliaria.terrenos.domain.repository.AmortizacionRepository;
import com.inmobiliaria.terrenos.domain.repository.PagoRepository;
import com.inmobiliaria.terrenos.domain.repository.PlanPagoRepository;
import com.inmobiliaria.terrenos.domain.service.amortizacion.MoraCalculator;
import com.inmobiliaria.terrenos.interfaces.mapper.PagoMapper;
import com.inmobiliaria.terrenos.shared.exception.BusinessException;
import com.inmobiliaria.terrenos.shared.exception.PagoException;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servicio dedicado al registro, consulta y aplicación de pagos sobre cuotas (SRP, ISP, DIP).
 * Delega cálculo de moratorios a {@link MoraCalculator}.
 *
 * @author Kevin
 * @version 3.0.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PagoService implements PagoApplicationUseCase {

    private final PlanPagoRepository planPagoRepository;
    private final AmortizacionRepository amortizacionRepository;
    private final PagoRepository pagoRepository;
    private final PagoMapper pagoMapper;
    private final MoraCalculator moraCalculator;
    private final ExecutionContextPort executionContextPort;

    @Override
    @Transactional
    public PagoResponse aplicarPago(CreatePagoRequest request) {
        Long tenantId = executionContextPort.requireTenantId();
        log.info("Aplicando pago de {} para plan de pago: {}", request.getMontoPagado(), request.getPlanPagoId());

        PlanPago planPago = planPagoRepository.findByIdAndTenantIdAndDeletedFalse(request.getPlanPagoId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de pago no encontrado"));

        actualizarEstadosVencidos(planPago);

        String currentUser = executionContextPort.currentUsernameOrDefault("SYSTEM");
        Long usuarioId = executionContextPort.currentUserId().orElse(1L);

        Pago pago = pagoMapper.toEntity(request);
        pago.setTenantId(tenantId);
        pago.setClienteId(planPago.getClienteId());
        pago.setEstado(EstadoPago.APLICADO);
        pago.setMontoACapital(BigDecimal.ZERO);
        pago.setMontoAInteres(BigDecimal.ZERO);
        pago.setMontoAMora(BigDecimal.ZERO);
        pago.setUsuarioId(usuarioId);
        pago.setCreatedBy(currentUser);
        pago.setUpdatedBy(currentUser);

        List<Amortizacion> amortizacionesAPagar = seleccionarAmortizacionesAPagar(request, tenantId, planPago);
        if (amortizacionesAPagar.isEmpty()) {
            throw PagoException.sinCuotasPendientes();
        }

        BigDecimal montoRestante = request.getMontoPagado();
        for (Amortizacion amortizacion : amortizacionesAPagar) {
            if (montoRestante.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            montoRestante = aplicarPagoAAmortizacion(amortizacion, montoRestante, pago, request.getFechaPago());
        }

        Pago pagoGuardado = pagoRepository.save(pago);
        log.info("Pago aplicado con ID: {}", pagoGuardado.getId());

        return pagoMapper.toResponse(pagoGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public PagoResponse obtenerPago(Long id) {
        Long tenantId = executionContextPort.requireTenantId();
        Pago pago = pagoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado"));
        return pagoMapper.toResponse(pago);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PagoResponse> listarPagosPorVenta(Long ventaId) {
        Long tenantId = executionContextPort.requireTenantId();
        PlanPago planPago = planPagoRepository.findByTenantIdAndVentaIdAndDeletedFalse(tenantId, ventaId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró plan de pago para esta venta"));

        return pagoRepository.findByPlanPagoId(tenantId, planPago.getId()).stream()
                .map(pagoMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PagoResponse> listarPagos() {
        Long tenantId = executionContextPort.requireTenantId();
        return pagoRepository.findByTenantIdAndDeletedFalse(tenantId).stream()
                .map(pagoMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void eliminarPago(Long id) {
        Long tenantId = executionContextPort.requireTenantId();
        Pago pago = pagoRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado"));

        if (pago.getEstado() != EstadoPago.APLICADO) {
            throw new BusinessException("Solo se pueden eliminar pagos aplicados", HttpStatus.CONFLICT);
        }

        pago.softDelete();
        pago.setUpdatedBy(executionContextPort.currentUsernameOrDefault("SYSTEM"));
        pagoRepository.save(pago);
        log.info("Pago eliminado lógicamente: {}", id);
    }

    @Transactional
    public void actualizarEstadosVencidos(PlanPago planPago) {
        log.debug("Actualizando estados vencidos para plan de pago: {}", planPago.getId());

        List<Amortizacion> amortizaciones = amortizacionRepository.findVencidasHastaFecha(
                planPago.getTenantId(), planPago.getId(), LocalDate.now()
        );

        for (Amortizacion amortizacion : amortizaciones) {
            long diasAtraso = ChronoUnit.DAYS.between(amortizacion.getFechaVencimiento(), LocalDate.now());
            diasAtraso -= planPago.getDiasGracia();
            if (diasAtraso < 0) {
                diasAtraso = 0;
            }

            amortizacion.setDiasAtraso((int) diasAtraso);

            if (diasAtraso > 0) {
                BigDecimal mora = moraCalculator.calcularMora(
                        amortizacion.getMontoPendiente(),
                        planPago.getTasaMoraMensual(),
                        (int) diasAtraso
                );
                amortizacion.setMoraAcumulada(mora);

                if (amortizacion.getEstado() == EstadoAmortizacion.PENDIENTE) {
                    amortizacion.setEstado(EstadoAmortizacion.VENCIDO);
                }
            }

            amortizacionRepository.save(amortizacion);
        }
    }

    private List<Amortizacion> seleccionarAmortizacionesAPagar(CreatePagoRequest request, Long tenantId, PlanPago planPago) {
        if (request.getAmortizacionId() != null) {
            Amortizacion amortizacion = amortizacionRepository
                    .findByIdAndTenantIdAndDeletedFalse(request.getAmortizacionId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Amortización no encontrada"));
            return List.of(amortizacion);
        }

        List<Amortizacion> amortizaciones = amortizacionRepository.findVencidasHastaFecha(
                tenantId, planPago.getId(), request.getFechaPago()
        );
        if (amortizaciones.isEmpty()) {
            amortizaciones = amortizacionRepository.findPendientesByPlanPagoId(tenantId, planPago.getId());
        }
        return amortizaciones;
    }

    private BigDecimal aplicarPagoAAmortizacion(Amortizacion amortizacion, BigDecimal montoDisponible,
                                                Pago pago, LocalDate fechaPago) {
        log.debug("Aplicando pago a amortización {}: monto disponible {}", amortizacion.getNumeroCuota(), montoDisponible);

        BigDecimal montoRestante = montoDisponible;

        // Prioridad de pago: 1) Mora, 2) Interés, 3) Capital
        if (amortizacion.getMoraAcumulada().compareTo(BigDecimal.ZERO) > 0 && montoRestante.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal pagoMora = montoRestante.min(amortizacion.getMoraAcumulada());
            amortizacion.setMoraAcumulada(amortizacion.getMoraAcumulada().subtract(pagoMora));
            pago.setMontoAMora(pago.getMontoAMora().add(pagoMora));
            montoRestante = montoRestante.subtract(pagoMora);
        }

        BigDecimal interesPendiente = amortizacion.getInteres().subtract(
                amortizacion.getMontoPagado().min(amortizacion.getInteres())
        );
        if (interesPendiente.compareTo(BigDecimal.ZERO) > 0 && montoRestante.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal pagoInteres = montoRestante.min(interesPendiente);
            pago.setMontoAInteres(pago.getMontoAInteres().add(pagoInteres));
            montoRestante = montoRestante.subtract(pagoInteres);
        }

        if (montoRestante.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal pagoCapital = montoRestante.min(amortizacion.getMontoPendiente());
            pago.setMontoACapital(pago.getMontoACapital().add(pagoCapital));
            montoRestante = montoRestante.subtract(pagoCapital);
        }

        BigDecimal totalPagadoEnEstaAmortizacion = montoDisponible.subtract(montoRestante);
        amortizacion.setMontoPagado(amortizacion.getMontoPagado().add(totalPagadoEnEstaAmortizacion));
        amortizacion.setMontoPendiente(amortizacion.getMontoCuota().subtract(amortizacion.getMontoPagado()));

        if (amortizacion.getMontoPendiente().compareTo(BigDecimal.ZERO) <= 0) {
            amortizacion.setEstado(EstadoAmortizacion.PAGADO);
            amortizacion.setFechaPago(fechaPago);
            amortizacion.setDiasAtraso(0);
        } else if (amortizacion.getMontoPagado().compareTo(BigDecimal.ZERO) > 0) {
            amortizacion.setEstado(EstadoAmortizacion.PARCIALMENTE_PAGADO);
        }

        amortizacionRepository.save(amortizacion);

        if (pago.getAmortizacionId() == null) {
            pago.setAmortizacionId(amortizacion.getId());
        }

        return montoRestante;
    }
}
