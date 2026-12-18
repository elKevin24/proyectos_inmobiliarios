package com.inmobiliaria.terrenos.application.service.visual.dashboard;

import java.util.Map;

/**
 * Estrategia para proveer métricas seguras multi-tenant al DashboardEngine (OCP).
 * Cada implementación representa un datasource predefinido en el catálogo cerrado;
 * el tenantId siempre es provisto por el motor desde ExecutionContextPort.
 */
public interface DashboardDataSourceProvider {

    String getDataSourceId();

    String getDisplayName();

    String getDescription();

    String getCategory();

    Object resolve(Long tenantId, Map<String, Object> filters);
}
