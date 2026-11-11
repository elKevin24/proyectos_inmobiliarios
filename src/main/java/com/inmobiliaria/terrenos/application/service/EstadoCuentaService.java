package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.pago.AmortizacionResponse;
import com.inmobiliaria.terrenos.application.dto.pago.EstadoCuentaResponse;
import com.inmobiliaria.terrenos.application.dto.pago.PagoResponse;
import com.inmobiliaria.terrenos.application.dto.pago.PlanPagoResponse;
import com.inmobiliaria.terrenos.application.dto.pago.TablaAmortizacionResponse;
import com.inmobiliaria.terrenos.application.port.in.EstadoCuentaUseCase;
import com.inmobiliaria.terrenos.application.port.in.PlanPagoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Amortizacion;
import com.inmobiliaria.terrenos.domain.entity.Cliente;
import com.inmobiliaria.terrenos.domain.entity.Pago;
import com.inmobiliaria.terrenos.domain.entity.PlanPago;
import com.inmobiliaria.terrenos.domain.entity.Proyecto;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.entity.Venta;
import com.inmobiliaria.terrenos.domain.enums.EstadoAmortizacion;
import com.inmobiliaria.terrenos.domain.enums.EstadoPago;
import com.inmobiliaria.terrenos.domain.repository.AmortizacionRepository;
import com.inmobiliaria.terrenos.domain.repository.ClienteRepository;
import com.inmobiliaria.terrenos.domain.repository.PagoRepository;
import com.inmobiliaria.terrenos.domain.repository.PlanPagoRepository;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.domain.repository.VentaRepository;
import com.inmobiliaria.terrenos.interfaces.mapper.AmortizacionMapper;
import com.inmobiliaria.terrenos.interfaces.mapper.PagoMapper;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servicio dedicado a consultas de Estado de Cuenta y Tabla de Amortización (SRP & DIP).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EstadoCuentaService implements EstadoCuentaUseCase {

    private final PlanPagoUseCase planPagoUseCase;
    private final PlanPagoRepository planPagoRepository;
    private final AmortizacionRepository amortizacionRepository;
    private final PagoRepository pagoRepository;
    private final VentaRepository ventaRepository;
    private final ClienteRepository clienteRepository;
    private final TerrenoRepository terrenoRepository;
    private final ProyectoRepository proyectoRepository;
    private final AmortizacionMapper amortizacionMapper;
    private final PagoMapper pagoMapper;
    private final ExecutionContextPort executionContextPort;

    @Override
    @Transactional(readOnly = true)
    public EstadoCuentaResponse obtenerEstadoCuenta(Long planPagoId) {
        Long tenantId = executionContextPort.requireTenantId();
        log.info("Generando estado de cuenta para plan de pago: {}", planPagoId);

        PlanPago planPago = planPagoRepository.findByIdAndTenantIdAndDeletedFalse(planPagoId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de pago no encontrado"));
        PlanPagoResponse planPagoResponse = planPagoUseCase.obtenerPlanPago(planPagoId);

        List<Amortizacion> amortizaciones = amortizacionRepository.findByPlanPagoId(tenantId, planPagoId);
        List<AmortizacionResponse> amortizacionesResponse = amortizacionMapper.toResponseList(amortizaciones);

        List<Pago> pagos = pagoRepository.findByPlanPagoId(tenantId, planPagoId);
        List<PagoResponse> pagosResponse = pagos.stream()
                .map(pagoMapper::toResponse)
                .collect(Collectors.toList());

        Venta venta = ventaRepository.findByIdAndTenantIdAndDeletedFalse(planPago.getVentaId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada"));

        Cliente cliente = planPago.getClienteId() != null
                ? clienteRepository.findByIdAndTenantIdAndDeletedFalse(planPago.getClienteId(), tenantId).orElse(null)
                : null;

        Terreno terreno = venta.getTerrenoId() != null
                ? terrenoRepository.findByIdAndTenantIdAndDeletedFalse(venta.getTerrenoId(), tenantId).orElse(null)
                : null;

        Proyecto proyecto = (terreno != null && terreno.getProyectoId() != null)
                ? proyectoRepository.findByIdAndTenantIdAndDeletedFalse(terreno.getProyectoId(), tenantId).orElse(null)
                : null;

        EstadoCuentaResponse.ResumenFinanciero resumen = calcularResumenFinanciero(planPago, amortizaciones, pagos);

        List<AmortizacionResponse> proximasAmortizaciones = amortizaciones.stream()
                .filter(a -> a.getEstado() == EstadoAmortizacion.PENDIENTE)
                .limit(3)
                .map(amortizacionMapper::toResponse)
                .collect(Collectors.toList());

        List<AmortizacionResponse> amortizacionesVencidas = amortizaciones.stream()
                .filter(a -> a.getEstado() == EstadoAmortizacion.VENCIDO)
                .map(amortizacionMapper::toResponse)
                .collect(Collectors.toList());

        return EstadoCuentaResponse.builder()
                .planPago(planPagoResponse)
                .clienteId(planPago.getClienteId())
                .clienteNombre(cliente != null ? cliente.getNombreCompleto() : "")
                .clienteEmail(cliente != null ? cliente.getEmail() : "")
                .clienteTelefono(cliente != null ? cliente.getTelefono() : "")
                .ventaId(planPago.getVentaId())
                .terrenoNumeroLote(terreno != null ? terreno.getNumeroLote() : "")
                .proyectoNombre(proyecto != null ? proyecto.getNombre() : "")
                .amortizaciones(amortizacionesResponse)
                .pagos(pagosResponse)
                .resumen(resumen)
                .proximasAmortizaciones(proximasAmortizaciones)
                .amortizacionesVencidas(amortizacionesVencidas)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TablaAmortizacionResponse obtenerTablaAmortizacion(Long planPagoId) {
        Long tenantId = executionContextPort.requireTenantId();

        PlanPago planPago = planPagoRepository.findByIdAndTenantIdAndDeletedFalse(planPagoId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de pago no encontrado"));

        List<Amortizacion> amortizaciones = amortizacionRepository.findByPlanPagoId(tenantId, planPagoId);
        List<AmortizacionResponse> amortizacionesResponse = amortizacionMapper.toResponseList(amortizaciones);

        TablaAmortizacionResponse.Totales totales = TablaAmortizacionResponse.Totales.builder()
                .totalCapital(amortizaciones.stream().map(Amortizacion::getCapital).reduce(BigDecimal.ZERO, BigDecimal::add))
                .totalInteres(amortizaciones.stream().map(Amortizacion::getInteres).reduce(BigDecimal.ZERO, BigDecimal::add))
                .totalPagos(amortizaciones.stream().map(Amortizacion::getMontoCuota).reduce(BigDecimal.ZERO, BigDecimal::add))
                .totalPagado(amortizaciones.stream().map(Amortizacion::getMontoPagado).reduce(BigDecimal.ZERO, BigDecimal::add))
                .totalPendiente(amortizaciones.stream().map(Amortizacion::getMontoPendiente).reduce(BigDecimal.ZERO, BigDecimal::add))
                .build();

        String clienteNombre = planPago.getClienteId() != null
                ? clienteRepository.findByIdAndTenantIdAndDeletedFalse(planPago.getClienteId(), tenantId)
                        .map(Cliente::getNombreCompleto).orElse("")
                : "";

        String terrenoNumeroLote = ventaRepository.findByIdAndTenantIdAndDeletedFalse(planPago.getVentaId(), tenantId)
                .map(Venta::getTerrenoId)
                .flatMap(terrenoId -> terrenoRepository.findByIdAndTenantIdAndDeletedFalse(terrenoId, tenantId))
                .map(Terreno::getNumeroLote)
                .orElse("");

        return TablaAmortizacionResponse.builder()
                .planPagoId(planPagoId)
                .clienteNombre(clienteNombre)
                .terrenoNumeroLote(terrenoNumeroLote)
                .montoFinanciado(planPago.getMontoFinanciado())
                .tasaInteresAnual(planPago.getTasaInteresAnual())
                .numeroPagos(planPago.getNumeroPagos())
                .frecuenciaPago(planPago.getFrecuenciaPago().getDescripcion())
                .amortizaciones(amortizacionesResponse)
                .totales(totales)
                .build();
    }

    private EstadoCuentaResponse.ResumenFinanciero calcularResumenFinanciero(
            PlanPago planPago, List<Amortizacion> amortizaciones, List<Pago> pagos) {

        BigDecimal totalPagado = amortizaciones.stream()
                .map(Amortizacion::getMontoPagado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPendiente = amortizaciones.stream()
                .map(Amortizacion::getMontoPendiente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPagadoCapital = pagos.stream()
                .filter(p -> p.getEstado() == EstadoPago.APLICADO)
                .map(Pago::getMontoACapital)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPagadoInteres = pagos.stream()
                .filter(p -> p.getEstado() == EstadoPago.APLICADO)
                .map(Pago::getMontoAInteres)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPagadoMora = pagos.stream()
                .filter(p -> p.getEstado() == EstadoPago.APLICADO)
                .map(Pago::getMontoAMora)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal moraAcumuladaTotal = amortizaciones.stream()
                .map(Amortizacion::getMoraAcumulada)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long cuotasPagadas = amortizaciones.stream().filter(a -> a.getEstado() == EstadoAmortizacion.PAGADO).count();
        long cuotasPendientes = amortizaciones.stream().filter(a -> a.getEstado() == EstadoAmortizacion.PENDIENTE).count();
        long cuotasVencidas = amortizaciones.stream().filter(a -> a.getEstado() == EstadoAmortizacion.VENCIDO).count();
        long cuotasParciales = amortizaciones.stream().filter(a -> a.getEstado() == EstadoAmortizacion.PARCIALMENTE_PAGADO).count();

        Amortizacion proximaAmortizacion = amortizaciones.stream()
                .filter(a -> a.getEstado() == EstadoAmortizacion.PENDIENTE)
                .findFirst()
                .orElse(null);

        LocalDate proximoVencimiento = null;
        BigDecimal montoProximaCuota = BigDecimal.ZERO;
        Integer diasParaProximoPago = null;

        if (proximaAmortizacion != null) {
            proximoVencimiento = proximaAmortizacion.getFechaVencimiento();
            montoProximaCuota = proximaAmortizacion.getMontoCuota();
            diasParaProximoPago = (int) ChronoUnit.DAYS.between(LocalDate.now(), proximoVencimiento);
        }

        Integer diasAtrasoMaximo = amortizaciones.stream()
                .map(Amortizacion::getDiasAtraso)
                .max(Integer::compareTo)
                .orElse(0);

        BigDecimal montoTotalCuotas = amortizaciones.stream()
                .map(Amortizacion::getMontoCuota)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal porcentajePagado = BigDecimal.ZERO;
        if (montoTotalCuotas.compareTo(BigDecimal.ZERO) > 0) {
            porcentajePagado = totalPagado.multiply(new BigDecimal("100"))
                    .divide(montoTotalCuotas, 2, RoundingMode.HALF_UP);
        }

        BigDecimal saldoCapital = proximaAmortizacion != null ? proximaAmortizacion.getSaldoRestante() : BigDecimal.ZERO;
        BigDecimal interesesPendientes = amortizaciones.stream()
                .filter(a -> a.getEstado() != EstadoAmortizacion.PAGADO)
                .map(Amortizacion::getInteres)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return EstadoCuentaResponse.ResumenFinanciero.builder()
                .montoTotal(planPago.getMontoTotal())
                .enganche(planPago.getEnganche())
                .montoFinanciado(planPago.getMontoFinanciado())
                .totalPagado(totalPagado)
                .totalPendiente(totalPendiente)
                .porcentajePagado(porcentajePagado)
                .totalPagadoCapital(totalPagadoCapital)
                .totalPagadoInteres(totalPagadoInteres)
                .totalPagadoMora(totalPagadoMora)
                .saldoCapital(saldoCapital)
                .interesesPendientes(interesesPendientes)
                .moraPendiente(moraAcumuladaTotal)
                .totalAdeudado(totalPendiente.add(moraAcumuladaTotal))
                .totalCuotas(amortizaciones.size())
                .cuotasPagadas((int) cuotasPagadas)
                .cuotasPendientes((int) cuotasPendientes)
                .cuotasVencidas((int) cuotasVencidas)
                .cuotasParcialesPagadas((int) cuotasParciales)
                .proximoVencimiento(proximoVencimiento)
                .montoproximaCuota(montoProximaCuota)
                .diasParaProximoPago(diasParaProximoPago)
                .diasAtrasoMaximo(diasAtrasoMaximo)
                .moraAcumuladaTotal(moraAcumuladaTotal)
                .estaCorriente(cuotasVencidas == 0)
                .tienePagosVencidos(cuotasVencidas > 0)
                .build();
    }
}
