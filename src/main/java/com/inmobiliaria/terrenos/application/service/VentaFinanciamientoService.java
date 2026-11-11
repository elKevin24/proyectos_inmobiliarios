package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.pago.CreatePlanPagoRequest;
import com.inmobiliaria.terrenos.application.dto.pago.PlanPagoRequest;
import com.inmobiliaria.terrenos.application.dto.pago.PlanPagoResponse;
import com.inmobiliaria.terrenos.application.dto.venta.VentaResponse;
import com.inmobiliaria.terrenos.application.port.in.PlanPagoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Amortizacion;
import com.inmobiliaria.terrenos.domain.entity.Pago;
import com.inmobiliaria.terrenos.domain.entity.Usuario;
import com.inmobiliaria.terrenos.domain.entity.Venta;
import com.inmobiliaria.terrenos.domain.enums.FrecuenciaPago;
import com.inmobiliaria.terrenos.domain.enums.TipoPlanPago;
import com.inmobiliaria.terrenos.domain.repository.AmortizacionRepository;
import com.inmobiliaria.terrenos.domain.repository.PagoRepository;
import com.inmobiliaria.terrenos.domain.repository.PlanPagoRepository;
import com.inmobiliaria.terrenos.domain.repository.UsuarioRepository;
import com.inmobiliaria.terrenos.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Servicio colaborador para la gestión del financiamiento, planes de pago y liberación financiera en ventas (SRP).
 */
@Service
@RequiredArgsConstructor
public class VentaFinanciamientoService {

    private static final Map<String, TipoPlanPago> TIPO_PLAN_ALIASES = Map.of(
            "CREDITO", TipoPlanPago.FINANCIAMIENTO_PROPIO,
            "APARTADO_CON_FINANCIAMIENTO", TipoPlanPago.FINANCIAMIENTO_PROPIO,
            "FINANCIAMIENTO", TipoPlanPago.FINANCIAMIENTO_PROPIO,
            "FINANCIAMIENTO_PROPIO", TipoPlanPago.FINANCIAMIENTO_PROPIO,
            "CREDITO_BANCARIO", TipoPlanPago.CREDITO_BANCARIO,
            "CONTADO", TipoPlanPago.CONTADO,
            "MIXTO", TipoPlanPago.MIXTO
    );

    private final PlanPagoRepository planPagoRepository;
    private final AmortizacionRepository amortizacionRepository;
    private final PagoRepository pagoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PlanPagoUseCase planPagoUseCase;
    private final ExecutionContextPort executionContextPort;

    public Long resolverUsuarioId(String currentUsername) {
        Optional<Long> contextUserId = executionContextPort.currentUserId();
        if (contextUserId.isPresent()) {
            return contextUserId.get();
        }
        if (usuarioRepository != null && currentUsername != null && !"SYSTEM".equals(currentUsername)) {
            Optional<Usuario> usuario = usuarioRepository.findByEmail(currentUsername);
            if (usuario.isPresent()) {
                return usuario.get().getId();
            }
        }
        return null;
    }

    public void adjuntarPlanPago(VentaResponse response, Long tenantId) {
        if (response == null || response.getId() == null || planPagoRepository == null || planPagoUseCase == null) {
            return;
        }
        planPagoRepository.findByTenantIdAndVentaIdAndDeletedFalse(tenantId, response.getId())
                .ifPresent(plan -> response.setPlanPago(planPagoUseCase.obtenerPlanPago(plan.getId())));
    }

    public PlanPagoResponse crearPlanPagoSiAplica(Venta venta, PlanPagoRequest planReq) {
        if (planReq == null || planPagoUseCase == null) {
            return null;
        }
        BigDecimal montoFinanciado = venta.getMontoFinal();
        if (montoFinanciado == null || montoFinanciado.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }

        TipoPlanPago tipoPlan = resolverTipoPlan(planReq.getTipoPlan());
        FrecuenciaPago frecuenciaPago = resolverFrecuenciaPago(planReq.getFrecuenciaPago());
        int numeroPagos = (planReq.getNumeroCuotas() != null && planReq.getNumeroCuotas() > 0)
                ? planReq.getNumeroCuotas()
                : 12;
        if (numeroPagos > 600) {
            throw new BusinessException("El número de cuotas no puede exceder 600", HttpStatus.BAD_REQUEST);
        }

        BigDecimal tasaInteres = planReq.getTasaInteres() != null ? planReq.getTasaInteres() : BigDecimal.ZERO;
        if (tasaInteres.compareTo(BigDecimal.ZERO) < 0 || tasaInteres.compareTo(new BigDecimal("100.00")) > 0) {
            throw new BusinessException("La tasa de interés debe estar entre 0 y 100", HttpStatus.BAD_REQUEST);
        }

        LocalDate fechaInicio = LocalDate.now();
        LocalDate fechaPrimerPago = calcularFechaPrimerPago(fechaInicio, planReq.getDiaPago());
        int plazoMeses = Math.min(600, Math.max(1, (int) Math.round((double) numeroPagos * frecuenciaPago.getDias() / 30.0)));

        CreatePlanPagoRequest planRequest = CreatePlanPagoRequest.builder()
                .ventaId(venta.getId())
                .tipoPlan(tipoPlan)
                .frecuenciaPago(frecuenciaPago)
                .montoTotal(venta.getPrecioTotal())
                .enganche(venta.getMontoApartadoAcreditado() != null ? venta.getMontoApartadoAcreditado() : BigDecimal.ZERO)
                .tasaInteresAnual(tasaInteres)
                .aplicaInteres(tasaInteres.compareTo(BigDecimal.ZERO) > 0)
                .numeroPagos(numeroPagos)
                .plazoMeses(plazoMeses)
                .fechaInicio(fechaInicio)
                .fechaPrimerPago(fechaPrimerPago)
                .notas(venta.getObservaciones())
                .build();

        return planPagoUseCase.crearPlanPago(planRequest);
    }

    public void liberarEstructuraFinanciera(Long tenantId, Long ventaId) {
        if (planPagoRepository == null) {
            return;
        }
        planPagoRepository.findByTenantIdAndVentaIdAndDeletedFalse(tenantId, ventaId).ifPresent(planPago -> {
            String username = executionContextPort.currentUsernameOrDefault("SYSTEM");
            List<Pago> pagos = pagoRepository.findByPlanPagoId(tenantId, planPago.getId());
            for (Pago pago : pagos) {
                pago.softDelete();
                pago.setUpdatedBy(username);
                pagoRepository.save(pago);
            }

            List<Amortizacion> amortizaciones = amortizacionRepository.findByPlanPagoId(tenantId, planPago.getId());
            for (Amortizacion amortizacion : amortizaciones) {
                amortizacion.softDelete();
                amortizacionRepository.save(amortizacion);
            }

            planPago.softDelete();
            planPago.setUpdatedBy(username);
            planPagoRepository.save(planPago);
        });
    }

    private TipoPlanPago resolverTipoPlan(String rawTipoPlan) {
        if (rawTipoPlan == null || rawTipoPlan.isBlank()) {
            return TipoPlanPago.FINANCIAMIENTO_PROPIO;
        }
        TipoPlanPago tipo = TIPO_PLAN_ALIASES.get(rawTipoPlan.trim().toUpperCase());
        if (tipo == null) {
            throw new BusinessException("Tipo de plan de pago inválido: " + rawTipoPlan, HttpStatus.BAD_REQUEST);
        }
        return tipo;
    }

    private FrecuenciaPago resolverFrecuenciaPago(String rawFrecuencia) {
        if (rawFrecuencia == null || rawFrecuencia.isBlank()) {
            return FrecuenciaPago.MENSUAL;
        }
        try {
            return FrecuenciaPago.valueOf(rawFrecuencia.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Frecuencia de pago inválida: " + rawFrecuencia, HttpStatus.BAD_REQUEST);
        }
    }

    private LocalDate calcularFechaPrimerPago(LocalDate fechaInicio, Integer diaPago) {
        int dia = (diaPago != null && diaPago >= 1 && diaPago <= 31) ? diaPago : 1;
        if (dia > fechaInicio.getDayOfMonth()) {
            return fechaInicio.withDayOfMonth(Math.min(dia, fechaInicio.lengthOfMonth()));
        }
        LocalDate siguienteMes = fechaInicio.plusMonths(1);
        return siguienteMes.withDayOfMonth(Math.min(dia, siguienteMes.lengthOfMonth()));
    }
}
