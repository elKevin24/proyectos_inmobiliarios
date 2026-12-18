package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.DashboardVisualConfig;

import java.util.List;
import java.util.Map;

/**
 * Plantilla por defecto del Dashboard Builder (Fase 3).
 * Usa exclusivamente datasources del catálogo seguro multi-tenant.
 */
public final class DashboardDefaultTemplate {

    public static final String TYPE_DASHBOARD = "DASHBOARD";
    public static final String DEFAULT_KEY = "default";

    private DashboardDefaultTemplate() {
    }

    public static DashboardVisualConfig defaultDashboard() {
        return DashboardVisualConfig.builder()
                .version(1)
                .grid(DashboardVisualConfig.GridLayoutConfig.builder()
                        .columns(12)
                        .rowHeight(60)
                        .gap(12)
                        .allowOverlap(false)
                        .compact(true)
                        .build())
                .global(DashboardVisualConfig.GlobalConfig.builder()
                        .title("Dashboard Ejecutivo")
                        .description("Resumen comercial y operativo multi-proyecto")
                        .theme("auto")
                        .globalRefreshInterval(60)
                        .editable(true)
                        .build())
                .dataSources(List.of(
                        ds("ventas-resumen", "Resumen de Ventas", "api", 300),
                        ds("terrenos-estado", "Terrenos por Estado", "api", 300),
                        ds("embudo-comercial", "Embudo Comercial", "api", 300),
                        ds("apartados-resumen", "Resumen de Apartados", "api", 180),
                        ds("proyectos-estadisticas", "Estadísticas por Proyecto", "api", 300)
                ))
                .widgets(List.of(
                        widget("kpi-ventas-totales", "Ventas Totales", "kpi", "ventas-resumen",
                                pos(0, 0, 3, 2),
                                Map.of("valueKey", "totalVentas", "subtitleKey", "montoTotalVentas", "format", "number", "color", "#22C55E")),
                        widget("kpi-terrenos-disp", "Terrenos Disponibles", "kpi", "terrenos-estado",
                                pos(3, 0, 3, 2),
                                Map.of("valueKey", "disponibles", "subtitleKey", "totalTerrenos", "format", "number", "color", "#3B82F6")),
                        widget("kpi-tasa-conversion", "Tasa de Conversión", "kpi", "ventas-resumen",
                                pos(6, 0, 3, 2),
                                Map.of("valueKey", "tasaConversion", "suffix", "%", "format", "percent", "color", "#8B5CF6")),
                        widget("kpi-apartados", "Apartados Activos", "kpi", "apartados-resumen",
                                pos(9, 0, 3, 2),
                                Map.of("valueKey", "activos", "subtitleKey", "vencidos", "format", "number", "color", "#F59E0B")),
                        widget("chart-terrenos-estado", "Distribución de Terrenos", "chart", "terrenos-estado",
                                pos(0, 2, 6, 4),
                                Map.of("chartType", "pie", "dataKey", "value", "nameKey", "name", "seriesKey", "series")),
                        widget("chart-embudo", "Embudo Comercial", "chart", "embudo-comercial",
                                pos(6, 2, 6, 4),
                                Map.of("chartType", "bar", "dataKey", "count", "nameKey", "stage", "seriesKey", "series")),
                        widget("table-proyectos", "Resumen por Proyecto", "table", "proyectos-estadisticas",
                                pos(0, 6, 12, 4),
                                Map.of("rowsKey", "rows", "columns", List.of("nombre", "totalTerrenos", "disponibles", "vendidos", "porcentajeOcupacion")))
                ))
                .build();
    }

    private static DashboardVisualConfig.DataSourceConfig ds(String id, String name, String type, int cacheTtl) {
        return DashboardVisualConfig.DataSourceConfig.builder()
                .id(id)
                .name(name)
                .type(type)
                .cacheTtl(cacheTtl)
                .build();
    }

    private static DashboardVisualConfig.WidgetPosition pos(int x, int y, int w, int h) {
        return DashboardVisualConfig.WidgetPosition.builder()
                .x(x).y(y).w(w).h(h)
                .minW(2).minH(2)
                .build();
    }

    private static DashboardVisualConfig.WidgetConfig widget(
            String id, String title, String type, String dataSource,
            DashboardVisualConfig.WidgetPosition position, Map<String, Object> config) {
        return DashboardVisualConfig.WidgetConfig.builder()
                .id(id)
                .title(title)
                .type(type)
                .dataSource(dataSource)
                .position(position)
                .config(config)
                .refreshInterval(60)
                .exportable(true)
                .mobileVisible(true)
                .build();
    }
}
