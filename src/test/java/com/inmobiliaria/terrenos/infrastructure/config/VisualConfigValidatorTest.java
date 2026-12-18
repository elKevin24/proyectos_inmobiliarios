package com.inmobiliaria.terrenos.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.VisualConfigUseCase;
import com.inmobiliaria.terrenos.application.service.visual.PipelineDefaultTemplate;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VisualConfigValidatorTest {

    private final VisualConfigValidator validator = new VisualConfigValidator(new ObjectMapper());

    @Test
    void plantillaDefault_esValida() {
        VisualConfigUseCase.ValidationResult result =
                validator.validate("PIPELINE", PipelineDefaultTemplate.defaultPipeline());
        assertTrue(result.valid(), () -> "errores: " + result.errors());
    }

    @Test
    void tipoDeAccionInvalido_esRechazado() {
        Map<String, Object> config = Map.of(
                "stages", List.of(
                        Map.of("id", "DISPONIBLE", "name", "Disponible", "order", 0, "isInitial", true),
                        Map.of("id", "APARTADO", "name", "Apartado", "order", 1)),
                "transitions", List.of(Map.of(
                        "id", "t1", "fromStage", "DISPONIBLE", "toStage", "APARTADO",
                        "actions", List.of(Map.of("id", "a1", "type", "TELEPORT")))));

        VisualConfigUseCase.ValidationResult result = validator.validate("PIPELINE", config);

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.contains("TELEPORT")));
    }

    @Test
    void etapasDuplicadas_sinInicial_yTransicionFantasma_sonRechazadas() {
        Map<String, Object> config = Map.of(
                "stages", List.of(
                        Map.of("id", "A", "name", "A", "order", 0),
                        Map.of("id", "A", "name", "A2", "order", 1)),
                "transitions", List.of(Map.of(
                        "id", "t1", "fromStage", "A", "toStage", "NOPE")));

        VisualConfigUseCase.ValidationResult result = validator.validate("PIPELINE", config);

        assertFalse(result.valid());
        assertTrue(result.errors().size() >= 3, () -> "errores: " + result.errors());
    }

    @Test
    void plano_plantillaDefault_esValido() {
        VisualConfigUseCase.ValidationResult result = validator.validate(
                "PLANO", com.inmobiliaria.terrenos.application.service.visual.PlanoDefaultTemplate.defaultPlano());
        assertTrue(result.valid(), () -> "errores: " + result.errors());
    }

    @Test
    void plano_layersDuplicadas_esRechazado() {
        Map<String, Object> config = Map.of("layers", List.of(
                Map.of("id", "lotes", "name", "Lotes"),
                Map.of("id", "lotes", "name", "Lotes otra vez")));

        VisualConfigUseCase.ValidationResult result = validator.validate("PLANO", config);

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.contains("duplicado")));
    }

    @Test
    void tipoDesconocido_esRechazado() {
        VisualConfigUseCase.ValidationResult result =
                validator.validate("INVENTADO", Map.of("x", 1));
        assertFalse(result.valid());
    }

    @Test
    void pipelineDeUnSoloStage_esRechazado() {
        var pipeline = PipelineVisualConfig.builder()
                .stages(List.of(PipelineVisualConfig.StageConfig.builder()
                        .id("UNICO").name("Única").order(0).isInitial(true).build()))
                .transitions(List.of())
                .build();
        // La plantilla real (4 etapas) sí valida; recortada a 1 etapa no.
        VisualConfigUseCase.ValidationResult result = validator.validate("PIPELINE", pipeline);
        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.contains("al menos 2")));
    }
}
