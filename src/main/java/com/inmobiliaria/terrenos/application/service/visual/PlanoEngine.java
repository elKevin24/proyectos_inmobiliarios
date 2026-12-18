package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.plano.CoordenadasPlano;
import com.inmobiliaria.terrenos.application.dto.plano.TerrenoVisualizacionResponse;
import com.inmobiliaria.terrenos.application.dto.visual.PlanoRenderData;
import com.inmobiliaria.terrenos.application.dto.visual.PlanoSnapResult;
import com.inmobiliaria.terrenos.application.dto.visual.PlanoVisualConfig;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Motor del plano interactivo (Fase 2): renderiza terrenos con los estilos
 * de la configuración visual, valida geometrías dibujadas y calcula snap.
 * Lógica pura y testeable, sin acceso a persistencia.
 */
@Component
public class PlanoEngine {

    /**
     * Renderiza las capas de la config con los terrenos estilizados.
     * Solo la capa con dataSource="terrenos" recibe features (Fase 2);
     * si esa capa está oculta, se renderiza vacía. Los estilos por estado
     * personalizados mandan sobre el color histórico por defecto.
     */
    public PlanoRenderData render(PlanoVisualConfig config, List<TerrenoVisualizacionResponse> terrenos) {
        List<PlanoVisualConfig.LayerConfig> layers = config != null && config.getLayers() != null
                ? config.getLayers() : List.of();
        List<TerrenoVisualizacionResponse> safeTerrenos = terrenos != null ? terrenos : List.of();

        List<PlanoRenderData.Layer> rendered = layers.stream()
                .sorted(Comparator.comparingInt(l -> l.getOrder() == null ? 0 : l.getOrder()))
                .map(layer -> {
                    PlanoRenderData.Layer out = PlanoRenderData.Layer.builder()
                            .id(layer.getId())
                            .name(layer.getName())
                            .order(layer.getOrder())
                            .visible(layer.getVisible() == null || layer.getVisible())
                            .locked(Boolean.TRUE.equals(layer.getLocked()))
                            .features(new ArrayList<>())
                            .build();
                    if ("terrenos".equals(layer.getDataSource()) && out.getVisible()) {
                        for (TerrenoVisualizacionResponse terreno : safeTerrenos) {
                            if (terreno.getCoordenadas() == null
                                    || terreno.getCoordenadas().getPuntos() == null
                                    || terreno.getCoordenadas().getPuntos().isEmpty()) {
                                continue;
                            }
                            out.getFeatures().add(toFeature(layer, terreno, config));
                        }
                    }
                    return out;
                })
                .toList();

        return PlanoRenderData.builder().layers(new ArrayList<>(rendered)).build();
    }

    private PlanoRenderData.Feature toFeature(PlanoVisualConfig.LayerConfig layer,
                                              TerrenoVisualizacionResponse terreno,
                                              PlanoVisualConfig config) {
        PlanoVisualConfig.StyleConfig style = null;
        if (config != null && config.getStateStyles() != null && terreno.getEstado() != null) {
            style = config.getStateStyles().get(terreno.getEstado().name());
        }
        String estadoColor = TerrenoVisualizacionResponse.getColorByEstado(terreno.getEstado());
        String fill = style != null && style.getFillColor() != null ? style.getFillColor() : estadoColor;

        boolean showLabel = (style == null || !Boolean.FALSE.equals(style.getShowLabel()))
                && !Boolean.FALSE.equals(layer.getShowLabels());
        String label = null;
        if (showLabel) {
            String template = layer.getLabelTemplate();
            label = template != null && !template.isBlank()
                    ? renderLabel(template, terreno)
                    : "Lote " + (terreno.getNumeroLote() != null ? terreno.getNumeroLote() : "");
        }

        return PlanoRenderData.Feature.builder()
                .terrenoId(terreno.getId())
                .numeroLote(terreno.getNumeroLote())
                .manzana(terreno.getManzana())
                .estado(terreno.getEstado())
                .puntos(terreno.getCoordenadas().getPuntos())
                .tipo(terreno.getCoordenadas().getTipo())
                .fillColor(fill)
                .strokeColor(style != null && style.getStrokeColor() != null ? style.getStrokeColor() : fill)
                .fillOpacity(style != null && style.getFillOpacity() != null ? style.getFillOpacity() : 0.3)
                .strokeOpacity(style != null && style.getStrokeOpacity() != null ? style.getStrokeOpacity() : 1.0)
                .strokeWidth(style != null && style.getStrokeWidth() != null ? style.getStrokeWidth() : 2)
                .showLabel(showLabel)
                .label(label)
                .build();
    }

    static String renderLabel(String template, TerrenoVisualizacionResponse terreno) {
        return template
                .replace("{{numeroLote}}", terreno.getNumeroLote() != null ? terreno.getNumeroLote() : "")
                .replace("{{manzana}}", terreno.getManzana() != null ? terreno.getManzana() : "")
                .replace("{{area}}", terreno.getArea() != null ? terreno.getArea().toPlainString() : "")
                .replace("{{estado}}", terreno.getEstado() != null ? terreno.getEstado().name() : "");
    }

    /**
     * Valida la geometría de un polígono dibujado: mínimo 3 puntos finitos,
     * sin duplicados consecutivos, con área > 0 y sin auto-intersecciones.
     */
    public List<String> validateGeometry(List<CoordenadasPlano.Punto> puntos) {
        List<String> errors = new ArrayList<>();
        if (puntos == null || puntos.size() < 3) {
            errors.add("El polígono necesita al menos 3 puntos");
            return errors;
        }
        for (int i = 0; i < puntos.size(); i++) {
            CoordenadasPlano.Punto p = puntos.get(i);
            if (p == null || p.getX() == null || p.getY() == null
                    || !Double.isFinite(p.getX()) || !Double.isFinite(p.getY())) {
                errors.add("Punto " + (i + 1) + " inválido (x/y no finitos)");
            }
        }
        if (!errors.isEmpty()) {
            return errors;
        }
        for (int i = 1; i < puntos.size(); i++) {
            if (puntos.get(i).getX().equals(puntos.get(i - 1).getX())
                    && puntos.get(i).getY().equals(puntos.get(i - 1).getY())) {
                errors.add("Hay puntos consecutivos duplicados en la posición " + (i + 1));
            }
        }
        if (hasSelfIntersection(puntos)) {
            errors.add("El polígono se auto-intersecta (figura inválida)");
            return errors;
        }
        if (Math.abs(signedArea(puntos)) < 1e-9) {
            errors.add("El polígono no tiene área (puntos colineales o repetidos)");
        }
        return errors;
    }

    /**
     * Ajusta un punto a vértices/aristas existentes o a la grilla según la
     * configuración de snap. Prioridad: VERTEX > EDGE > GRID.
     */
    public PlanoSnapResult calculateSnap(double x, double y, List<CoordenadasPlano.Punto> existing,
                                         PlanoVisualConfig config) {
        if (config == null || config.getSnap() == null) {
            return PlanoSnapResult.builder().x(x).y(y).build();
        }
        PlanoVisualConfig.SnapConfig snap = config.getSnap();
        double tolerance = snap.getTolerance() != null ? snap.getTolerance() : 10.0;
        List<CoordenadasPlano.Punto> points = existing != null ? existing : List.of();

        if (!Boolean.FALSE.equals(snap.getVertices())) {
            CoordenadasPlano.Punto best = null;
            double bestDistance = Double.MAX_VALUE;
            for (CoordenadasPlano.Punto p : points) {
                if (p == null || p.getX() == null || p.getY() == null) {
                    continue;
                }
                double d = Math.hypot(p.getX() - x, p.getY() - y);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = p;
                }
            }
            if (best != null && bestDistance <= tolerance) {
                return PlanoSnapResult.builder()
                        .x(best.getX()).y(best.getY()).snappedTo("VERTEX").distance(bestDistance).build();
            }
        }

        if (!Boolean.FALSE.equals(snap.getEdges())) {
            double bestDistance = Double.MAX_VALUE;
            double[] bestPoint = null;
            for (int i = 1; i < points.size(); i++) {
                CoordenadasPlano.Punto a = points.get(i - 1);
                CoordenadasPlano.Punto b = points.get(i);
                if (a == null || b == null || a.getX() == null || b.getX() == null) {
                    continue;
                }
                double[] projected = projectOnSegment(x, y, a.getX(), a.getY(), b.getX(), b.getY());
                double d = Math.hypot(projected[0] - x, projected[1] - y);
                if (d < bestDistance) {
                    bestDistance = d;
                    bestPoint = projected;
                }
            }
            if (bestPoint != null && bestDistance <= tolerance) {
                return PlanoSnapResult.builder()
                        .x(bestPoint[0]).y(bestPoint[1]).snappedTo("EDGE").distance(bestDistance).build();
            }
        }

        boolean gridEnabled = Boolean.TRUE.equals(snap.getGrid())
                || (config.getGrid() != null && Boolean.TRUE.equals(config.getGrid().getForcedSnap()));
        if (gridEnabled && config.getGrid() != null && config.getGrid().getCellSize() != null
                && config.getGrid().getCellSize() > 0) {
            double cell = config.getGrid().getCellSize();
            double gx = Math.round(x / cell) * cell;
            double gy = Math.round(y / cell) * cell;
            double d = Math.hypot(gx - x, gy - y);
            if (d > 0) {
                return PlanoSnapResult.builder().x(gx).y(gy).snappedTo("GRID").distance(d).build();
            }
        }

        return PlanoSnapResult.builder().x(x).y(y).build();
    }

    // ===== Geometría =====

    private double signedArea(List<CoordenadasPlano.Punto> puntos) {
        double sum = 0;
        int n = puntos.size();
        for (int i = 0; i < n; i++) {
            CoordenadasPlano.Punto a = puntos.get(i);
            CoordenadasPlano.Punto b = puntos.get((i + 1) % n);
            sum += a.getX() * b.getY() - b.getX() * a.getY();
        }
        return sum / 2.0;
    }

    private boolean hasSelfIntersection(List<CoordenadasPlano.Punto> puntos) {
        int n = puntos.size();
        for (int i = 0; i < n; i++) {
            CoordenadasPlano.Punto a1 = puntos.get(i);
            CoordenadasPlano.Punto a2 = puntos.get((i + 1) % n);
            for (int j = i + 1; j < n; j++) {
                if (i == j) {
                    continue;
                }
                // Segmentos adyacentes comparten vértice: se omiten
                if (j == i + 1 || (i == 0 && j == n - 1)) {
                    continue;
                }
                CoordenadasPlano.Punto b1 = puntos.get(j);
                CoordenadasPlano.Punto b2 = puntos.get((j + 1) % n);
                if (segmentsIntersect(a1, a2, b1, b2)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean segmentsIntersect(CoordenadasPlano.Punto p1, CoordenadasPlano.Punto p2,
                                      CoordenadasPlano.Punto p3, CoordenadasPlano.Punto p4) {
        double d1 = cross(p3.getX(), p3.getY(), p4.getX(), p4.getY(), p1.getX(), p1.getY());
        double d2 = cross(p3.getX(), p3.getY(), p4.getX(), p4.getY(), p2.getX(), p2.getY());
        double d3 = cross(p1.getX(), p1.getY(), p2.getX(), p2.getY(), p3.getX(), p3.getY());
        double d4 = cross(p1.getX(), p1.getY(), p2.getX(), p2.getY(), p4.getX(), p4.getY());
        return ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0))
                && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0));
    }

    private double cross(double ax, double ay, double bx, double by, double cx, double cy) {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }

    private double[] projectOnSegment(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        double lengthSq = dx * dx + dy * dy;
        if (lengthSq == 0) {
            return new double[]{ax, ay};
        }
        double t = ((px - ax) * dx + (py - ay) * dy) / lengthSq;
        t = Math.max(0, Math.min(1, t));
        return new double[]{ax + t * dx, ay + t * dy};
    }
}
