package com.inmobiliaria.terrenos.application.dto.visual;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Configuración visual del Dashboard Builder.
 *
 * @author Kevin
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Configuración visual del Dashboard")
public class DashboardVisualConfig {

    @Schema(description = "Versión del schema", example = "1", defaultValue = "1")
    @Builder.Default
    private Integer version = 1;

    @NotNull
    @Size(min = 1)
    @Valid
    @Schema(description = "Widgets en el dashboard", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<@Valid WidgetConfig> widgets;

    @Valid
    @Schema(description = "Configuración del grid layout")
    private GridLayoutConfig grid;

    @Valid
    @Schema(description = "Datasources disponibles")
    private List<@Valid DataSourceConfig> dataSources;

    @Valid
    @Schema(description = "Configuración global")
    private GlobalConfig global;

    // ===== NESTED CONFIG CLASSES =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de un widget")
    public static class WidgetConfig {
        @NotBlank
        @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$")
        @Schema(description = "ID único del widget", example = "ventas-mes", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @NotBlank
        @Size(max = 100)
        @Schema(description = "Título visible", example = "Ventas del Mes", requiredMode = Schema.RequiredMode.REQUIRED)
        private String title;

        @NotNull
        @Schema(description = "Tipo de widget", allowableValues = {
            "kpi",           // Tarjeta KPI simple
            "chart",         // Gráfico (Recharts)
            "table",         // Tabla paginada
            "map",           // Mapa Leaflet
            "list",          // Lista de cards
            "progress",      // Barra de progreso
            "custom"         // Componente React personalizado
        }, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @Schema(description = "Datasource a usar (referencia a dataSources)", example = "ventas-mensuales")
        private String dataSource;

        @Valid
        @Schema(description = "Posición y tamaño en grid")
        private WidgetPosition position;

        @Valid
        @Schema(description = "Configuración específica por tipo")
        private Object config;

        @Schema(description = "Intervalo de auto-refresh en segundos (0 = manual)", example = "60")
        @Builder.Default
        private Integer refreshInterval = 0;

        @Schema(description = "Filtros por defecto")
        private Map<String, Object> defaultFilters;

        @Schema(description = "Permitir exportar datos")
        @Builder.Default
        private Boolean exportable = true;

        @Schema(description = "Mostrar en móvil")
        @Builder.Default
        private Boolean mobileVisible = true;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Posición en grid (GridStack)")
    public static class WidgetPosition {
        @Min(0) @Schema(description = "Columna inicial (0-based)", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer x;

        @Min(0) @Schema(description = "Fila inicial (0-based)", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer y;

        @Min(1) @Max(12) @Schema(description = "Ancho en columnas (1-12)", example = "6", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer w;

        @Min(1) @Max(20) @Schema(description = "Alto en filas", example = "4", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer h;

        @Min(1) @Schema(description = "Ancho mínimo", example = "2")
        @Builder.Default
        private Integer minW = 2;

        @Min(1) @Schema(description = "Alto mínimo", example = "2")
        @Builder.Default
        private Integer minH = 2;

        @Max(12) @Schema(description = "Ancho máximo", example = "12")
        private Integer maxW;

        @Max(20) @Schema(description = "Alto máximo", example = "10")
        private Integer maxH;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de datasource")
    public static class DataSourceConfig {
        @NotBlank
        @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$")
        @Schema(description = "ID único", example = "ventas-mensuales", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @NotBlank @Size(max = 100)
        @Schema(description = "Nombre visible", example = "Ventas Mensuales", requiredMode = Schema.RequiredMode.REQUIRED)
        private String name;

        @NotNull
        @Schema(description = "Tipo de fuente", allowableValues = {
            "api",           // Endpoint REST interno
            "sql",           // Query SQL nativa (solo lectura)
            "derived",       // Calculado desde otros datasources
            "static"         // Datos estáticos
        }, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @Schema(description = "Configuración específica por tipo")
        @Valid
        private Object config;

        @Schema(description = "Cache TTL en segundos", example = "300")
        @Builder.Default
        private Integer cacheTtl = 300;

        @Schema(description = "Parámetros que acepta")
        private List<DataSourceParam> params;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Parámetro de datasource")
    public static class DataSourceParam {
        @NotBlank @Schema(description = "Nombre del parámetro", example = "fechaInicio", requiredMode = Schema.RequiredMode.REQUIRED)
        private String name;

        @NotNull @Schema(description = "Tipo", allowableValues = {"string", "number", "boolean", "date", "select"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @Schema(description = "Etiqueta", example = "Fecha Inicio")
        private String label;

        @Schema(description = "Valor por defecto")
        private Object defaultValue;

        @Schema(description = "Opciones para select")
        private List<DataSourceOption> options;

        @Schema(description = "Requerido")
        @Builder.Default
        private Boolean required = false;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Opción de select")
    public static class DataSourceOption {
        @NotBlank @Schema(description = "Valor", example = "2026-01", requiredMode = Schema.RequiredMode.REQUIRED)
        private String value;

        @NotBlank @Schema(description = "Etiqueta", example = "Enero 2026", requiredMode = Schema.RequiredMode.REQUIRED)
        private String label;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración global del dashboard")
    public static class GlobalConfig {
        @Schema(description = "Título del dashboard", example = "Dashboard Ejecutivo")
        private String title;

        @Schema(description = "Descripción")
        private String description;

        @Schema(description = "Tema", allowableValues = {"light", "dark", "auto"})
        @Builder.Default
        private String theme = "auto";

        @Schema(description = "Auto-refresh global en segundos (0 = desactivado)", example = "60")
        @Builder.Default
        private Integer globalRefreshInterval = 0;

        @Schema(description = "Permitir edición en runtime")
        @Builder.Default
        private Boolean editable = true;

        @Schema(description = "Configuración de exportación PDF")
        private ExportConfig export;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de exportación")
    public static class ExportConfig {
        @Schema(description = "Incluir header con logo")
        @Builder.Default
        private Boolean includeHeader = true;

        @Schema(description = "Incluir timestamp")
        @Builder.Default
        private Boolean includeTimestamp = true;

        @Schema(description = "Orientación", allowableValues = {"portrait", "landscape"})
        @Builder.Default
        private String orientation = "landscape";

        @Schema(description = "Tamaño de página", allowableValues = {"A4", "A3", "Letter"})
        @Builder.Default
        private String pageSize = "A4";
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración del grid layout")
    public static class GridLayoutConfig {
        @Min(1) @Max(24) @Schema(description = "Columnas del grid", example = "12", requiredMode = Schema.RequiredMode.REQUIRED)
        @Builder.Default
        private Integer columns = 12;

        @Min(10) @Schema(description = "Alto de fila en px", example = "40", requiredMode = Schema.RequiredMode.REQUIRED)
        @Builder.Default
        private Integer rowHeight = 40;

        @Min(0) @Schema(description = "Gap entre widgets en px", example = "8")
        @Builder.Default
        private Integer gap = 8;

        @Schema(description = "Permitir widgets superpuestos (drag)")
        @Builder.Default
        private Boolean allowOverlap = false;

        @Schema(description = "Compactar hacia arriba")
        @Builder.Default
        private Boolean compact = true;
    }
}