package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.reporte.DashboardResponse;
import com.inmobiliaria.terrenos.application.dto.reporte.ProyectoEstadisticasResponse;

import java.util.List;

/**
 * Puerto de entrada para reportes y estadísticas del negocio (ISP).
 */
public interface ReporteUseCase {

    DashboardResponse obtenerDashboard();

    List<ProyectoEstadisticasResponse> obtenerEstadisticasPorProyecto();

    ProyectoEstadisticasResponse obtenerEstadisticasProyecto(Long proyectoId);
}
