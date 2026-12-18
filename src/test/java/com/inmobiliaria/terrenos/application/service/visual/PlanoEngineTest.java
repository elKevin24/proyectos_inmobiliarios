package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.plano.CoordenadasPlano;
import com.inmobiliaria.terrenos.application.dto.plano.TerrenoVisualizacionResponse;
import com.inmobiliaria.terrenos.application.dto.visual.PlanoRenderData;
import com.inmobiliaria.terrenos.application.dto.visual.PlanoSnapResult;
import com.inmobiliaria.terrenos.application.dto.visual.PlanoVisualConfig;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlanoEngineTest {

    private PlanoEngine engine;
    private PlanoVisualConfig config;

    @BeforeEach
    void setUp() {
        engine = new PlanoEngine();
        config = PlanoDefaultTemplate.defaultPlano();
    }

    private TerrenoVisualizacionResponse terreno(long id, String numero, EstadoTerreno estado, boolean conCoordenadas) {
        TerrenoVisualizacionResponse t = TerrenoVisualizacionResponse.builder()
                .id(id)
                .numeroLote(numero)
                .manzana("A")
                .estado(estado)
                .area(new BigDecimal("200.00"))
                .build();
        t.setEstadoAndColor(estado);
        if (conCoordenadas) {
            t.setCoordenadas(CoordenadasPlano.builder()
                    .tipo("poligono")
                    .puntos(List.of(
                            new CoordenadasPlano.Punto(0.0, 0.0),
                            new CoordenadasPlano.Punto(10.0, 0.0),
                            new CoordenadasPlano.Punto(10.0, 10.0),
                            new CoordenadasPlano.Punto(0.0, 10.0)))
                    .build());
        }
        return t;
    }

    @Test
    void render_aplicaEstilosPorEstadoYLabelPorDefecto() {
        PlanoRenderData data = engine.render(config, List.of(
                terreno(1L, "A-01", EstadoTerreno.DISPONIBLE, true),
                terreno(2L, "A-02", EstadoTerreno.VENDIDO, true),
                terreno(3L, "A-03", EstadoTerreno.APARTADO, false)));

        PlanoRenderData.Layer lotes = data.getLayers().stream()
                .filter(l -> "lotes".equals(l.getId())).findFirst().orElseThrow();
        assertEquals(2, lotes.getFeatures().size(), "sin coordenadas no se renderiza");
        assertEquals("#4CAF50", lotes.getFeatures().get(0).getFillColor());
        assertEquals("#F44336", lotes.getFeatures().get(1).getFillColor());
        assertEquals("Lote A-01", lotes.getFeatures().get(0).getLabel());
        assertTrue(lotes.getFeatures().get(0).getShowLabel());
    }

    @Test
    void render_capaLotesOculta_featuresVacias() {
        config.getLayers().stream()
                .filter(l -> "lotes".equals(l.getId()))
                .forEach(l -> l.setVisible(false));

        PlanoRenderData data = engine.render(config, List.of(terreno(1L, "A-01", EstadoTerreno.DISPONIBLE, true)));

        PlanoRenderData.Layer lotes = data.getLayers().stream()
                .filter(l -> "lotes".equals(l.getId())).findFirst().orElseThrow();
        assertFalse(lotes.getVisible());
        assertTrue(lotes.getFeatures().isEmpty());
    }

    @Test
    void render_labelTemplatePersonalizado() {
        config.getLayers().stream()
                .filter(l -> "lotes".equals(l.getId()))
                .forEach(l -> l.setLabelTemplate("Mz {{manzana}} · Lote {{numeroLote}} · {{area}} m²"));

        PlanoRenderData data = engine.render(config, List.of(terreno(1L, "A-01", EstadoTerreno.DISPONIBLE, true)));

        PlanoRenderData.Layer lotes = data.getLayers().stream()
                .filter(l -> "lotes".equals(l.getId())).findFirst().orElseThrow();
        assertEquals("Mz A · Lote A-01 · 200.00 m²", lotes.getFeatures().get(0).getLabel());
    }

    @Test
    void validateGeometry_poligonoValido_sinErrores() {
        List<CoordenadasPlano.Punto> cuadrado = List.of(
                new CoordenadasPlano.Punto(0.0, 0.0),
                new CoordenadasPlano.Punto(10.0, 0.0),
                new CoordenadasPlano.Punto(10.0, 10.0),
                new CoordenadasPlano.Punto(0.0, 10.0));
        assertTrue(engine.validateGeometry(cuadrado).isEmpty());
    }

    @Test
    void validateGeometry_menosDeTresPuntos_falla() {
        List<CoordenadasPlano.Punto> pocos = List.of(
                new CoordenadasPlano.Punto(0.0, 0.0),
                new CoordenadasPlano.Punto(5.0, 5.0));
        assertFalse(engine.validateGeometry(pocos).isEmpty());
    }

    @Test
    void validateGeometry_autoIntersectado_falla() {
        // Figura "moño": (0,0)->(10,10)->(10,0)->(0,10)
        List<CoordenadasPlano.Punto> bowtie = List.of(
                new CoordenadasPlano.Punto(0.0, 0.0),
                new CoordenadasPlano.Punto(10.0, 10.0),
                new CoordenadasPlano.Punto(10.0, 0.0),
                new CoordenadasPlano.Punto(0.0, 10.0));
        List<String> errors = engine.validateGeometry(bowtie);
        assertTrue(errors.stream().anyMatch(e -> e.contains("auto-intersecta")), () -> errors.toString());
    }

    @Test
    void validateGeometry_colineales_sinArea_falla() {
        List<CoordenadasPlano.Punto> linea = List.of(
                new CoordenadasPlano.Punto(0.0, 0.0),
                new CoordenadasPlano.Punto(5.0, 5.0),
                new CoordenadasPlano.Punto(10.0, 10.0));
        assertFalse(engine.validateGeometry(linea).isEmpty());
    }

    @Test
    void calculateSnap_verticeCercano_ajusta() {
        List<CoordenadasPlano.Punto> existentes = List.of(
                new CoordenadasPlano.Punto(100.0, 100.0),
                new CoordenadasPlano.Punto(200.0, 100.0));

        PlanoSnapResult result = engine.calculateSnap(103.0, 98.0, existentes, config);

        assertEquals("VERTEX", result.getSnappedTo());
        assertEquals(100.0, result.getX());
        assertEquals(100.0, result.getY());
    }

    @Test
    void calculateSnap_sinPuntosCercanos_noAjusta() {
        List<CoordenadasPlano.Punto> existentes = List.of(
                new CoordenadasPlano.Punto(100.0, 100.0));

        PlanoSnapResult result = engine.calculateSnap(500.0, 500.0, existentes, config);

        assertNull(result.getSnappedTo());
        assertEquals(500.0, result.getX());
    }

    @Test
    void calculateSnap_gridForzada_ajustaAGrilla() {
        config.setSnap(PlanoVisualConfig.SnapConfig.builder()
                .vertices(true).edges(true).grid(false).tolerance(5).build());
        config.setGrid(PlanoVisualConfig.GridConfig.builder()
                .visible(true).cellSize(50).forcedSnap(true).build());

        PlanoSnapResult result = engine.calculateSnap(123.0, 187.0, List.of(), config);

        assertEquals("GRID", result.getSnappedTo());
        assertEquals(100.0, result.getX());
        assertEquals(200.0, result.getY());
    }
}
