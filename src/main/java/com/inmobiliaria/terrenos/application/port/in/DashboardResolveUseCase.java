package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.visual.DashboardResolveResponse;
import com.inmobiliaria.terrenos.application.dto.visual.DashboardVisualConfig;

import java.util.List;

/**
 * Puerto de entrada para la resolución segura de widgets del Dashboard Builder (ISP).
 */
public interface DashboardResolveUseCase {

    /**
     * Resuelve los datos de todos los widgets del dashboard identificado por configKey
     * para el tenant autenticado.
     */
    DashboardResolveResponse resolveDashboard(String configKey);

    /**
     * Resuelve los datos de una configuración de dashboard recibida directamente (preview/builder).
     */
    DashboardResolveResponse resolveConfig(DashboardVisualConfig config, String configKey);

    /**
     * Lista el catálogo cerrado y seguro de métricas/datasources soportados por el motor.
     */
    List<DashboardResolveResponse.MetricDefinition> listAvailableMetrics();
}
