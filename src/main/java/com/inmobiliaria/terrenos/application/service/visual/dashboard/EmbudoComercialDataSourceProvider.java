package com.inmobiliaria.terrenos.application.service.visual.dashboard;

import com.inmobiliaria.terrenos.domain.enums.EstadoApartado;
import com.inmobiliaria.terrenos.domain.repository.ApartadoRepository;
import com.inmobiliaria.terrenos.domain.repository.CotizacionRepository;
import com.inmobiliaria.terrenos.domain.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class EmbudoComercialDataSourceProvider implements DashboardDataSourceProvider {

    private final CotizacionRepository cotizacionRepository;
    private final ApartadoRepository apartadoRepository;
    private final VentaRepository ventaRepository;

    @Override
    public String getDataSourceId() {
        return "embudo-comercial";
    }

    @Override
    public String getDisplayName() {
        return "Embudo Comercial";
    }

    @Override
    public String getDescription() {
        return "Comparativo de volumen en Cotizaciones, Apartados Activos y Ventas Cerradas";
    }

    @Override
    public String getCategory() {
        return "chart";
    }

    @Override
    public Object resolve(Long tenantId, Map<String, Object> filters) {
        long cotizaciones = cotizacionRepository.countByTenantIdAndDeletedFalse(tenantId);
        long apartados = apartadoRepository.countByTenantIdAndEstadoAndDeletedFalse(tenantId, EstadoApartado.ACTIVO);
        long ventas = ventaRepository.countByTenantIdAndDeletedFalse(tenantId);

        return Map.of(
                "series", List.of(
                        Map.of("stage", "Cotizaciones", "count", cotizaciones),
                        Map.of("stage", "Apartados", "count", apartados),
                        Map.of("stage", "Ventas", "count", ventas)
                )
        );
    }
}
