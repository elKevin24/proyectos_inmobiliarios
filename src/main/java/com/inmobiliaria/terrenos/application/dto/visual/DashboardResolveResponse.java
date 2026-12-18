package com.inmobiliaria.terrenos.application.dto.visual;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Respuesta de resolución de datos del Dashboard Engine (Fase 3).
 * Contiene los datos resueltos para cada widget configurado sin exponer
 * consultas SQL ni datos de otros tenants.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos resueltos de los widgets de un dashboard")
public class DashboardResolveResponse {

    @Schema(description = "Clave del dashboard resuelto", example = "default")
    private String configKey;

    @Schema(description = "Marca de tiempo de resolución")
    private Instant resolvedAt;

    @Builder.Default
    @Schema(description = "Lista de widgets con sus datos resueltos")
    private List<ResolvedWidgetData> widgets = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Datos resueltos de un widget individual")
    public static class ResolvedWidgetData {
        private String widgetId;
        private String title;
        private String type;
        private String dataSource;
        private Object data;
        private boolean cached;
        private String error;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Definición de métrica segura disponible en el catálogo")
    public static class MetricDefinition {
        private String id;
        private String name;
        private String description;
        private String category;
    }
}
