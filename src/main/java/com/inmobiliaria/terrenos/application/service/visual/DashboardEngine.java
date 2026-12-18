package com.inmobiliaria.terrenos.application.service.visual;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.application.dto.visual.DashboardResolveResponse;
import com.inmobiliaria.terrenos.application.dto.visual.DashboardVisualConfig;
import com.inmobiliaria.terrenos.application.dto.visual.VisualConfigDto;
import com.inmobiliaria.terrenos.application.port.in.DashboardResolveUseCase;
import com.inmobiliaria.terrenos.application.port.in.VisualConfigUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.application.service.visual.dashboard.DashboardDataSourceProvider;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import com.inmobiliaria.terrenos.shared.exception.VisualConfigException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Motor de resolución de Dashboard Builder (Fase 3).
 * Evalúa cada widget contra el catálogo cerrado y seguro de métricas multi-tenant
 * con soporte de caché Redis. Rechaza cualquier intento de SQL libre.
 */
@Service
@Slf4j
public class DashboardEngine implements DashboardResolveUseCase {

    private final VisualConfigUseCase visualConfigUseCase;
    private final ExecutionContextPort executionContextPort;
    private final DashboardWidgetCacheService widgetCacheService;
    private final ObjectMapper objectMapper;
    private final Map<String, DashboardDataSourceProvider> providersById;

    public DashboardEngine(
            VisualConfigUseCase visualConfigUseCase,
            ExecutionContextPort executionContextPort,
            DashboardWidgetCacheService widgetCacheService,
            ObjectMapper objectMapper,
            List<DashboardDataSourceProvider> providers) {
        this.visualConfigUseCase = visualConfigUseCase;
        this.executionContextPort = executionContextPort;
        this.widgetCacheService = widgetCacheService;
        this.objectMapper = objectMapper;
        this.providersById = new LinkedHashMap<>();
        if (providers != null) {
            for (DashboardDataSourceProvider p : providers) {
                this.providersById.put(p.getDataSourceId(), p);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResolveResponse resolveDashboard(String configKey) {
        String key = (configKey == null || configKey.isBlank())
                ? DashboardDefaultTemplate.DEFAULT_KEY
                : configKey.trim();

        DashboardVisualConfig config;
        try {
            VisualConfigDto dto = visualConfigUseCase.getActiveConfig(DashboardDefaultTemplate.TYPE_DASHBOARD, key);
            config = toDashboardConfig(dto);
        } catch (ResourceNotFoundException e) {
            if (DashboardDefaultTemplate.DEFAULT_KEY.equals(key)) {
                config = DashboardDefaultTemplate.defaultDashboard();
            } else {
                throw e;
            }
        }
        return resolveConfig(config, key);
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResolveResponse resolveConfig(DashboardVisualConfig config, String configKey) {
        Long tenantId = executionContextPort.requireTenantId();
        List<DashboardVisualConfig.WidgetConfig> widgets = config != null && config.getWidgets() != null
                ? config.getWidgets()
                : List.of();

        Map<String, DashboardVisualConfig.DataSourceConfig> dsMap = new LinkedHashMap<>();
        if (config != null && config.getDataSources() != null) {
            for (DashboardVisualConfig.DataSourceConfig ds : config.getDataSources()) {
                dsMap.put(ds.getId(), ds);
            }
        }

        List<DashboardResolveResponse.ResolvedWidgetData> resolvedWidgets = new ArrayList<>();
        for (DashboardVisualConfig.WidgetConfig widget : widgets) {
            resolvedWidgets.add(resolveSingleWidget(widget, dsMap.get(widget.getDataSource()), tenantId));
        }

        return DashboardResolveResponse.builder()
                .configKey(configKey)
                .resolvedAt(Instant.now())
                .widgets(resolvedWidgets)
                .build();
    }

    @Override
    public List<DashboardResolveResponse.MetricDefinition> listAvailableMetrics() {
        return providersById.values().stream()
                .map(p -> DashboardResolveResponse.MetricDefinition.builder()
                        .id(p.getDataSourceId())
                        .name(p.getDisplayName())
                        .description(p.getDescription())
                        .category(p.getCategory())
                        .build())
                .toList();
    }

    private DashboardResolveResponse.ResolvedWidgetData resolveSingleWidget(
            DashboardVisualConfig.WidgetConfig widget,
            DashboardVisualConfig.DataSourceConfig dsConfig,
            Long tenantId) {

        String dsId = widget.getDataSource();
        if (dsConfig != null && "sql".equalsIgnoreCase(dsConfig.getType())) {
            return DashboardResolveResponse.ResolvedWidgetData.builder()
                    .widgetId(widget.getId())
                    .title(widget.getTitle())
                    .type(widget.getType())
                    .dataSource(dsId)
                    .cached(false)
                    .error("Datasource SQL libre no permitido por política de seguridad; use el catálogo de métricas")
                    .build();
        }

        if (dsConfig != null && "static".equalsIgnoreCase(dsConfig.getType())) {
            return DashboardResolveResponse.ResolvedWidgetData.builder()
                    .widgetId(widget.getId())
                    .title(widget.getTitle())
                    .type(widget.getType())
                    .dataSource(dsId)
                    .data(dsConfig.getConfig())
                    .cached(false)
                    .build();
        }

        if (dsId == null || dsId.isBlank()) {
            return DashboardResolveResponse.ResolvedWidgetData.builder()
                    .widgetId(widget.getId())
                    .title(widget.getTitle())
                    .type(widget.getType())
                    .cached(false)
                    .data(Map.of())
                    .build();
        }

        DashboardDataSourceProvider provider = providersById.get(dsId);
        if (provider == null) {
            return DashboardResolveResponse.ResolvedWidgetData.builder()
                    .widgetId(widget.getId())
                    .title(widget.getTitle())
                    .type(widget.getType())
                    .dataSource(dsId)
                    .cached(false)
                    .error("Datasource no registrado en catálogo seguro: " + dsId)
                    .build();
        }

        try {
            boolean useCache = dsConfig == null || dsConfig.getCacheTtl() == null || dsConfig.getCacheTtl() > 0;
            Object data = useCache
                    ? widgetCacheService.resolveCached(provider, tenantId, widget.getDefaultFilters())
                    : provider.resolve(tenantId, widget.getDefaultFilters() != null ? widget.getDefaultFilters() : Map.of());

            return DashboardResolveResponse.ResolvedWidgetData.builder()
                    .widgetId(widget.getId())
                    .title(widget.getTitle())
                    .type(widget.getType())
                    .dataSource(dsId)
                    .data(data)
                    .cached(useCache)
                    .build();
        } catch (Exception e) {
            log.warn("Error resolviendo widget '{}' (ds={}): {}", widget.getId(), dsId, e.getMessage());
            return DashboardResolveResponse.ResolvedWidgetData.builder()
                    .widgetId(widget.getId())
                    .title(widget.getTitle())
                    .type(widget.getType())
                    .dataSource(dsId)
                    .cached(false)
                    .error("Error al resolver métrica: " + e.getMessage())
                    .build();
        }
    }

    private DashboardVisualConfig toDashboardConfig(VisualConfigDto dto) {
        Object raw = dto.getConfigJson();
        try {
            if (raw instanceof String str) {
                return objectMapper.readValue(str, DashboardVisualConfig.class);
            }
            return objectMapper.convertValue(raw, DashboardVisualConfig.class);
        } catch (Exception e) {
            throw VisualConfigException.invalida("El dashboard almacenado no es legible: " + e.getMessage());
        }
    }
}
