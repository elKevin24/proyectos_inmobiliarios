package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.service.visual.dashboard.DashboardDataSourceProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Servicio dedicado para cachear en Redis (o memoria en perfil test)
 * la resolución de datasources de Dashboard aislados por tenant_id.
 */
@Service
@Slf4j
public class DashboardWidgetCacheService {

    @Cacheable(
            value = "dashboard_widgets",
            key = "'tenant:' + #tenantId + ':ds:' + #provider.dataSourceId",
            condition = "#tenantId != null"
    )
    public Object resolveCached(DashboardDataSourceProvider provider, Long tenantId, Map<String, Object> filters) {
        log.debug("Resolviendo datasource '{}' para tenant {} (cache miss)", provider.getDataSourceId(), tenantId);
        return provider.resolve(tenantId, filters != null ? filters : Map.of());
    }
}
