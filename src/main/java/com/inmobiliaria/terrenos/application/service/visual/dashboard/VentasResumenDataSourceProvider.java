package com.inmobiliaria.terrenos.application.service.visual.dashboard;

import com.inmobiliaria.terrenos.domain.enums.EstadoVenta;
import com.inmobiliaria.terrenos.domain.repository.CotizacionRepository;
import com.inmobiliaria.terrenos.domain.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class VentasResumenDataSourceProvider implements DashboardDataSourceProvider {

    private final VentaRepository ventaRepository;
    private final CotizacionRepository cotizacionRepository;

    @Override
    public String getDataSourceId() {
        return "ventas-resumen";
    }

    @Override
    public String getDisplayName() {
        return "Resumen de Ventas";
    }

    @Override
    public String getDescription() {
        return "KPIs de ventas totales, monto vendido, comisiones, ticket promedio y tasa de conversión";
    }

    @Override
    public String getCategory() {
        return "kpi";
    }

    @Override
    public Object resolve(Long tenantId, Map<String, Object> filters) {
        long totalVentas = ventaRepository.countByTenantIdAndDeletedFalse(tenantId);
        long ventasPagadas = ventaRepository.countByTenantIdAndEstadoAndDeletedFalse(tenantId, EstadoVenta.PAGADO);
        long ventasPendientes = ventaRepository.countByTenantIdAndEstadoAndDeletedFalse(tenantId, EstadoVenta.PENDIENTE);
        BigDecimal montoTotalVentas = ventaRepository.sumTotalVentas(tenantId);
        BigDecimal montoComisiones = ventaRepository.sumTotalComisiones(tenantId);
        long totalCotizaciones = cotizacionRepository.countByTenantIdAndDeletedFalse(tenantId);

        BigDecimal montoSeguro = montoTotalVentas != null ? montoTotalVentas : BigDecimal.ZERO;
        BigDecimal ticketPromedio = totalVentas > 0
                ? montoSeguro.divide(BigDecimal.valueOf(totalVentas), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal tasaConversion = totalCotizaciones > 0
                ? BigDecimal.valueOf(totalVentas * 100.0 / totalCotizaciones).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalVentas", totalVentas);
        result.put("ventasPagadas", ventasPagadas);
        result.put("ventasPendientes", ventasPendientes);
        result.put("montoTotalVentas", montoSeguro);
        result.put("montoTotalComisiones", montoComisiones != null ? montoComisiones : BigDecimal.ZERO);
        result.put("ticketPromedio", ticketPromedio);
        result.put("tasaConversion", tasaConversion);
        return result;
    }
}
