package com.inmobiliaria.terrenos.application.service.visual;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonLogicEvaluatorTest {

    private JsonLogicEvaluator evaluator;

    @BeforeEach
    void setUp() {
        evaluator = new JsonLogicEvaluator(new ObjectMapper());
    }

    @Test
    void nullRulePermite() {
        assertTrue(evaluator.evaluate(null, Map.of()));
    }

    @Test
    void varSimpleYAnidada() {
        Map<String, Object> data = Map.of(
                "montoApartado", 5000,
                "entity", Map.of("precioTotal", 100000, "estado", "DISPONIBLE"));
        assertTrue(evaluator.evaluate(Map.of("var", "entity.estado"), data));
        assertFalse(evaluator.evaluate(Map.of("var", "inexistente"), data));
    }

    @Test
    void comparacionesNumericas() {
        Map<String, Object> data = Map.of("entity", Map.of("montoApartado", 5000));
        assertTrue(evaluator.evaluate(
                Map.of(">", List.of(Map.of("var", "entity.montoApartado"), 0)), data));
        assertFalse(evaluator.evaluate(
                Map.of("<", List.of(Map.of("var", "entity.montoApartado"), 1000)), data));
        assertTrue(evaluator.evaluate(
                Map.of(">=", List.of(Map.of("var", "entity.montoApartado"), 5000)), data));
        assertTrue(evaluator.evaluate(
                Map.of("==", List.of(Map.of("var", "entity.montoApartado"), 5000)), data));
        assertFalse(evaluator.evaluate(
                Map.of("!=", List.of(Map.of("var", "entity.montoApartado"), 5000)), data));
    }

    @Test
    void andOrNot() {
        Map<String, Object> data = Map.of("a", 1, "b", 2);
        assertTrue(evaluator.evaluate(Map.of("and", List.of(
                Map.of("==", List.of(Map.of("var", "a"), 1)),
                Map.of("==", List.of(Map.of("var", "b"), 2)))), data));
        assertFalse(evaluator.evaluate(Map.of("and", List.of(
                Map.of("==", List.of(Map.of("var", "a"), 1)),
                Map.of("==", List.of(Map.of("var", "b"), 99)))), data));
        assertTrue(evaluator.evaluate(Map.of("or", List.of(
                Map.of("==", List.of(Map.of("var", "a"), 99)),
                Map.of("==", List.of(Map.of("var", "b"), 2)))), data));
        assertTrue(evaluator.evaluate(Map.of("not", List.of(
                Map.of("==", List.of(Map.of("var", "a"), 99)))), data));
    }

    @Test
    void literalBooleano() {
        assertTrue(evaluator.evaluate(true, Map.of()));
        assertFalse(evaluator.evaluate(false, Map.of()));
    }
}
