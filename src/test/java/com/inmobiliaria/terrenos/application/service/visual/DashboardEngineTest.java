package com.inmobiliaria.terrenos.application.service.visual;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.application.dto.visual.DashboardResolveResponse;
import com.inmobiliaria.terrenos.application.dto.visual.DashboardVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.VisualConfigUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.application.service.visual.dashboard.DashboardDataSourceProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardEngineTest {

    @Mock
    private VisualConfigUseCase visualConfigUseCase;

    @Mock
    private ExecutionContextPort executionContextPort;

    @Mock
    private DashboardWidgetCacheService widgetCacheService;

    @Mock
    private DashboardDataSourceProvider ventasProvider;

    private DashboardEngine engine;

    @BeforeEach
    void setUp() {
        lenient().when(ventasProvider.getDataSourceId()).thenReturn("ventas-resumen");
        lenient().when(ventasProvider.getDisplayName()).thenReturn("Resumen de Ventas");
        lenient().when(ventasProvider.getDescription()).thenReturn("KPIs de ventas");
        lenient().when(ventasProvider.getCategory()).thenReturn("kpi");

        engine = new DashboardEngine(
                visualConfigUseCase,
                executionContextPort,
                widgetCacheService,
                new ObjectMapper(),
                List.of(ventasProvider)
        );
    }

    @Test
    void listAvailableMetrics_returnsCatalogFromProviders() {
        List<DashboardResolveResponse.MetricDefinition> metrics = engine.listAvailableMetrics();
        assertThat(metrics).hasSize(1);
        assertThat(metrics.get(0).getId()).isEqualTo("ventas-resumen");
        assertThat(metrics.get(0).getCategory()).isEqualTo("kpi");
    }

    @Test
    void resolveConfig_usesTenantIdAndCacheForCatalogProvider() {
        when(executionContextPort.requireTenantId()).thenReturn(42L);
        when(widgetCacheService.resolveCached(eq(ventasProvider), eq(42L), any()))
                .thenReturn(Map.of("totalVentas", 15));

        DashboardVisualConfig config = DashboardVisualConfig.builder()
                .widgets(List.of(
                        DashboardVisualConfig.WidgetConfig.builder()
                                .id("w1")
                                .title("Ventas")
                                .type("kpi")
                                .dataSource("ventas-resumen")
                                .build()
                ))
                .build();

        DashboardResolveResponse response = engine.resolveConfig(config, "default");

        assertThat(response.getWidgets()).hasSize(1);
        DashboardResolveResponse.ResolvedWidgetData w = response.getWidgets().get(0);
        assertThat(w.isCached()).isTrue();
        assertThat(w.getError()).isNull();
        assertThat(w.getData()).isEqualTo(Map.of("totalVentas", 15));
        verify(widgetCacheService).resolveCached(eq(ventasProvider), eq(42L), any());
    }

    @Test
    void resolveConfig_rejectsFreeSqlDatasourceForSecurity() {
        when(executionContextPort.requireTenantId()).thenReturn(42L);

        DashboardVisualConfig config = DashboardVisualConfig.builder()
                .dataSources(List.of(
                        DashboardVisualConfig.DataSourceConfig.builder()
                                .id("raw-sql")
                                .name("Raw SQL")
                                .type("sql")
                                .config(Map.of("query", "SELECT * FROM usuarios"))
                                .build()
                ))
                .widgets(List.of(
                        DashboardVisualConfig.WidgetConfig.builder()
                                .id("w-sql")
                                .title("Hack")
                                .type("table")
                                .dataSource("raw-sql")
                                .build()
                ))
                .build();

        DashboardResolveResponse response = engine.resolveConfig(config, "custom");

        assertThat(response.getWidgets()).hasSize(1);
        assertThat(response.getWidgets().get(0).getError()).contains("SQL libre no permitido");
        assertThat(response.getWidgets().get(0).getData()).isNull();
    }

    @Test
    void resolveConfig_returnsErrorForUnknownDatasource() {
        when(executionContextPort.requireTenantId()).thenReturn(42L);

        DashboardVisualConfig config = DashboardVisualConfig.builder()
                .widgets(List.of(
                        DashboardVisualConfig.WidgetConfig.builder()
                                .id("w-unknown")
                                .title("Unknown")
                                .type("kpi")
                                .dataSource("no-existe")
                                .build()
                ))
                .build();

        DashboardResolveResponse response = engine.resolveConfig(config, "custom");

        assertThat(response.getWidgets().get(0).getError()).contains("no registrado en catálogo seguro");
    }
}
