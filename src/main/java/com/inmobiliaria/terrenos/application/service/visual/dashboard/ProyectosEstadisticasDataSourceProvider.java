package com.inmobiliaria.terrenos.application.service.visual.dashboard;

import com.inmobiliaria.terrenos.application.dto.reporte.ProyectoEstadisticasResponse;
import com.inmobiliaria.terrenos.application.port.in.ReporteUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ProyectosEstadisticasDataSourceProvider implements DashboardDataSourceProvider {

    private final ReporteUseCase reporteUseCase;

    @Override
    public String getDataSourceId() {
        return "proyectos-estadisticas";
    }

    @Override
    public String getDisplayName() {
        return "Estadísticas por Proyecto";
    }

    @Override
    public String getDescription() {
        return "Tabla comparativa de proyectos con lotes disponibles, vendidos, ocupación y monto vendido";
    }

    @Override
    public String getCategory() {
        return "table";
    }

    @Override
    public Object resolve(Long tenantId, Map<String, Object> filters) {
        List<ProyectoEstadisticasResponse> stats = reporteUseCase.obtenerEstadisticasPorProyecto();
        return Map.of(
                "totalProyectos", stats.size(),
                "rows", stats
        );
    }
}
