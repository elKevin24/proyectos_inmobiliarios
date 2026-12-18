package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.PlanoVisualConfig;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plantilla del plano por defecto por proyecto (config key "proyecto-{id}").
 * Los colores por estado coinciden con la paleta histórica del plano
 * interactivo (#4CAF50/#FFC107/#F44336/#2196F3) para no cambiar el look
 * actual cuando el tenant aún no personaliza su config.
 */
public final class PlanoDefaultTemplate {

    public static final String TYPE_PLANO = "PLANO";

    private PlanoDefaultTemplate() {
    }

    public static String configKeyForProyecto(Long proyectoId) {
        return "proyecto-" + proyectoId;
    }

    public static PlanoVisualConfig defaultPlano() {
        Map<String, PlanoVisualConfig.StyleConfig> stateStyles = new LinkedHashMap<>();
        stateStyles.put("DISPONIBLE", style("#4CAF50"));
        stateStyles.put("APARTADO", style("#FFC107"));
        stateStyles.put("VENDIDO", style("#F44336"));
        stateStyles.put("RESERVADO", style("#2196F3"));

        return PlanoVisualConfig.builder()
                .version(1)
                .layers(List.of(
                        layer("imagen", "Imagen de fondo", "image", 0, "custom"),
                        layer("lotes", "Lotes", "polygon", 10, "terrenos"),
                        layer("manzanas", "Manzanas", "polygon", 20, "custom"),
                        layer("areas_comunes", "Áreas comunes", "polygon", 30, "areas_comunes"),
                        layer("vias", "Vías", "polyline", 40, "vias")))
                .tools(PlanoVisualConfig.ToolConfig.builder()
                        .polygon(true)
                        .rectangle(true)
                        .circle(true)
                        .marker(true)
                        .text(false)
                        .measure(true)
                        .editVertices(true)
                        .rotate(false)
                        .scale(false)
                        .defaultTool("polygon")
                        .build())
                .snap(PlanoVisualConfig.SnapConfig.builder()
                        .vertices(true)
                        .edges(true)
                        .grid(false)
                        .guides(true)
                        .tolerance(10)
                        .showIndicator(true)
                        .build())
                .stateStyles(stateStyles)
                .grid(PlanoVisualConfig.GridConfig.builder()
                        .visible(false)
                        .cellSize(50)
                        .color("#E5E7EB")
                        .lineWidth(1)
                        .forcedSnap(false)
                        .build())
                .viewport(PlanoVisualConfig.ViewportConfig.builder()
                        .zoom(1)
                        .build())
                .build();
    }

    private static PlanoVisualConfig.StyleConfig style(String color) {
        return PlanoVisualConfig.StyleConfig.builder()
                .fillColor(color)
                .strokeColor(color)
                .fillOpacity(0.3)
                .strokeOpacity(1.0)
                .strokeWidth(2)
                .strokeStyle("solid")
                .showLabel(true)
                .build();
    }

    private static PlanoVisualConfig.LayerConfig layer(String id, String name, String type, int order, String dataSource) {
        return PlanoVisualConfig.LayerConfig.builder()
                .id(id)
                .name(name)
                .type(type)
                .order(order)
                .visible(true)
                .locked(false)
                .opacity(1.0)
                .showLabels(true)
                .dataSource(dataSource)
                .build();
    }
}
