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
 * Configuración visual del Plano Interactivo (Editor + Viewer).
 *
 * @author Kevin
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Configuración visual del Plano Interactivo")
public class PlanoVisualConfig {

    @Schema(description = "Versión del schema", example = "1", defaultValue = "1")
    @Builder.Default
    private Integer version = 1;

    @NotNull(message = "Debe haber al menos una capa")
    @Size(min = 1)
    @Valid
    @Schema(description = "Capas del plano (orden = z-index)", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<@Valid LayerConfig> layers;

    @Valid
    @Schema(description = "Herramientas de dibujo habilitadas")
    private ToolConfig tools;

    @Valid
    @Schema(description = "Configuración de snap/imán")
    private SnapConfig snap;

    @Valid
    @Schema(description = "Estilos por estado de terreno")
    private Map<String, @Valid StyleConfig> stateStyles;

    @Valid
    @Schema(description = "Configuración de grid")
    private GridConfig grid;

    @Valid
    @Schema(description = "Configuración de viewport inicial")
    private ViewportConfig viewport;

    // ===== NESTED CONFIG CLASSES =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de una capa")
    public static class LayerConfig {
        @NotBlank
        @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$")
        @Schema(description = "ID único de la capa", example = "lotes", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @NotBlank
        @Size(max = 50)
        @Schema(description = "Nombre visible", example = "Lotes Vendibles", requiredMode = Schema.RequiredMode.REQUIRED)
        private String name;

        @NotNull
        @Schema(description = "Tipo de capa", allowableValues = {"polygon", "polyline", "point", "image", "grid"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @Schema(description = "Orden z-index (0 = fondo)", example = "10")
        @Builder.Default
        private Integer order = 0;

        @Schema(description = "Visible por defecto")
        @Builder.Default
        private Boolean visible = true;

        @Schema(description = "Bloqueada (no editable)")
        @Builder.Default
        private Boolean locked = false;

        @Schema(description = "Opacidad (0-1)", example = "1.0")
        @Builder.Default
        private Double opacity = 1.0;

        @Schema(description = "Color por defecto para features sin estado", example = "#3B82F6")
        private String defaultColor;

        @Schema(description = "Estilo de línea", allowableValues = {"solid", "dashed", "dotted"})
        @Builder.Default
        private String lineStyle = "solid";

        @Schema(description = "Grosor de línea en px", example = "2")
        @Builder.Default
        private Integer lineWidth = 2;

        @Schema(description = "Mostrar labels en features")
        @Builder.Default
        private Boolean showLabels = true;

        @Schema(description = "Template para label (ej: \"{{numeroLote}} - {{area}}m²\")")
        private String labelTemplate;

        @Schema(description = "Campos que se pueden editar en propiedades")
        private List<String> editableFields;

        @Schema(description = "Fuente de datos", allowableValues = {"terrenos", "areas_comunes", "vias", "equipamiento", "custom"})
        @Builder.Default
        private String dataSource = "custom";

        @Schema(description = "Filtro por defecto (ej: estado=DISPONIBLE)")
        private String defaultFilter;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Herramientas de dibujo habilitadas")
    public static class ToolConfig {
        @Schema(description = "Permitir dibujar polígonos")
        @Builder.Default
        private Boolean polygon = true;

        @Schema(description = "Permitir dibujar rectángulos")
        @Builder.Default
        private Boolean rectangle = true;

        @Schema(description = "Permitir dibujar círculos")
        @Builder.Default
        private Boolean circle = false;

        @Schema(description = "Permitir dibujar marcadores/puntos")
        @Builder.Default
        private Boolean marker = true;

        @Schema(description = "Permitir dibujar texto")
        @Builder.Default
        private Boolean text = false;

        @Schema(description = "Permitir medir distancias/áreas")
        @Builder.Default
        private Boolean measure = true;

        @Schema(description = "Permitir editar vértices existentes")
        @Builder.Default
        private Boolean editVertices = true;

        @Schema(description = "Permitir rotar features")
        @Builder.Default
        private Boolean rotate = false;

        @Schema(description = "Permitir escalar features")
        @Builder.Default
        private Boolean scale = false;

        @Schema(description = "Herramienta activa por defecto")
        @Builder.Default
        private String defaultTool = "polygon";

        @Schema(description = "Atajos de teclado personalizados")
        private Map<String, String> shortcuts;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de snap/imán")
    public static class SnapConfig {
        @Schema(description = "Snap a vértices de otros features")
        @Builder.Default
        private Boolean vertices = true;

        @Schema(description = "Snap a bordes/segmentos")
        @Builder.Default
        private Boolean edges = true;

        @Schema(description = "Snap a grid")
        @Builder.Default
        private Boolean grid = false;

        @Schema(description = "Snap a guías (líneas de referencia)")
        @Builder.Default
        private Boolean guides = true;

        @Schema(description = "Distancia de snap en px (viewport)", example = "10")
        @Builder.Default
        private Integer tolerance = 10;

        @Schema(description = "Mostrar indicador visual de snap")
        @Builder.Default
        private Boolean showIndicator = true;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Estilo visual por estado")
    public static class StyleConfig {
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$")
        @Schema(description = "Color de relleno", example = "#22C55E", requiredMode = Schema.RequiredMode.REQUIRED)
        private String fillColor;

        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$")
        @Schema(description = "Color de borde", example = "#16A34A")
        private String strokeColor;

        @Schema(description = "Opacidad de relleno (0-1)", example = "0.6")
        @Builder.Default
        private Double fillOpacity = 0.6;

        @Schema(description = "Opacidad de borde (0-1)", example = "1.0")
        @Builder.Default
        private Double strokeOpacity = 1.0;

        @Schema(description = "Grosor de borde en px", example = "2")
        @Builder.Default
        private Integer strokeWidth = 2;

        @Schema(description = "Estilo de línea", allowableValues = {"solid", "dashed", "dotted"})
        @Builder.Default
        private String strokeStyle = "solid";

        @Schema(description = "Mostrar label")
        @Builder.Default
        private Boolean showLabel = true;

        @Schema(description = "Color del label", example = "#FFFFFF")
        private String labelColor;

        @Schema(description = "Tamaño de fuente del label", example = "12")
        private Integer labelFontSize;

        @Schema(description = "Icono para marcadores (SVG o emoji)")
        private String icon;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de grid")
    public static class GridConfig {
        @Schema(description = "Grid visible")
        @Builder.Default
        private Boolean visible = false;

        @Schema(description = "Tamaño de celda en px (viewport)", example = "50")
        @Builder.Default
        private Integer cellSize = 50;

        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$")
        @Schema(description = "Color del grid", example = "#E5E7EB")
        @Builder.Default
        private String color = "#E5E7EB";

        @Schema(description = "Grosor de líneas", example = "1")
        @Builder.Default
        private Integer lineWidth = 1;

        @Schema(description = "Snap a grid forzado")
        @Builder.Default
        private Boolean forcedSnap = false;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Viewport inicial")
    public static class ViewportConfig {
        @Schema(description = "Latitud centro", example = "19.4326")
        private Double lat;

        @Schema(description = "Longitud centro", example = "-99.1332")
        private Double lng;

        @Schema(description = "Zoom inicial (0-20)", example = "16")
        @Builder.Default
        private Integer zoom = 16;

        @Schema(description = "Bounds iniciales [[swLat, swLng], [neLat, neLng]]")
        private List<List<Double>> bounds;
    }
}