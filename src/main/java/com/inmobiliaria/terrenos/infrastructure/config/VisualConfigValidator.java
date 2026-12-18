package com.inmobiliaria.terrenos.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.application.port.in.VisualConfigUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Validador de configuraciones visuales (Fase 1).
 *
 * Nota de integración: la versión paralela dependía de
 * com.github.fge:json-schema-validator, que no está en el pom (build
 * offline) y no es compatible de forma segura con el stack actual.
 * Se valida con reglas estructurales y semánticas equivalentes para
 * los tipos de la Fase 1 (en especial PIPELINE: ≥2 etapas con
 * id/nombre/order, sin duplicados, transiciones a etapas existentes
 * se verifican en el motor). Los archivos
 * resources/schemas/visual-config/*.json quedan para una futura
 * migración a everit-json-schema.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class VisualConfigValidator {

    private final ObjectMapper objectMapper;

    /**
     * Valida la configuración (acepta Map ya parseado, DTO tipado o String JSON).
     */
    public VisualConfigUseCase.ValidationResult validate(String configType, Object configJson) {
        if (configType == null || configType.isBlank()) {
            return new VisualConfigUseCase.ValidationResult(false,
                    List.of("El tipo de configuración es obligatorio"), List.of());
        }
        Map<String, Object> config = asMap(configJson);
        if (config == null) {
            return new VisualConfigUseCase.ValidationResult(false,
                    List.of("La configuración JSON debe ser un objeto válido"), List.of());
        }

        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        switch (configType.toUpperCase()) {
            case "PIPELINE" -> validatePipelineBasic(config, errors);
            case "PLANO" -> validatePlanoBasic(config, errors);
            case "DASHBOARD" -> validateDashboardBasic(config, warnings);
            case "FORM" -> validateFormBasic(config, errors);
            case "WORKFLOW" -> validateWorkflowBasic(config, errors);
            default -> errors.add("Tipo de configuración no válido: " + configType
                    + " (válidos: PIPELINE, PLANO, DASHBOARD, FORM, WORKFLOW)");
        }
        return new VisualConfigUseCase.ValidationResult(errors.isEmpty(), errors, warnings);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object configJson) {
        if (configJson == null) {
            return null;
        }
        try {
            if (configJson instanceof Map<?, ?> map) {
                return (Map<String, Object>) map;
            }
            if (configJson instanceof String str) {
                return objectMapper.readValue(str, Map.class);
            }
            // DTO tipado (PipelineVisualConfig, etc.) u otro objeto serializable
            return objectMapper.convertValue(configJson, Map.class);
        } catch (Exception e) {
            log.warn("[VisualConfigValidator] configJson no convertible a objeto: {}", e.getMessage());
            return null;
        }
    }

    private void validatePipelineBasic(Map<String, Object> config, List<String> errors) {
        Object stagesRaw = config.get("stages");
        if (!(stagesRaw instanceof List<?> stages) || stages.size() < 2) {
            errors.add("Pipeline debe tener al menos 2 etapas");
            return;
        }
        java.util.Set<String> ids = new java.util.HashSet<>();
        boolean hasInitial = false;
        for (int i = 0; i < stages.size(); i++) {
            if (!(stages.get(i) instanceof Map<?, ?> stage)) {
                errors.add("Stage[" + i + "] debe ser un objeto");
                continue;
            }
            Object id = stage.get("id");
            if (id == null || id.toString().isBlank()) {
                errors.add("Stage[" + i + "] debe tener id");
            } else if (!ids.add(id.toString())) {
                errors.add("Stage ID duplicado: " + id);
            }
            if (stage.get("name") == null || stage.get("name").toString().isBlank()) {
                errors.add("Stage[" + i + "] debe tener name");
            }
            if (stage.get("order") == null) {
                errors.add("Stage[" + i + "] debe tener order");
            }
            if (Boolean.TRUE.equals(stage.get("isInitial"))) {
                hasInitial = true;
            }
        }
        if (!hasInitial) {
            errors.add("Pipeline debe tener al menos una etapa inicial (isInitial=true)");
        }
        if (config.get("transitions") instanceof List<?> transitions) {
            for (Object t : transitions) {
                if (t instanceof Map<?, ?> transition) {
                    Object from = transition.get("fromStage");
                    Object to = transition.get("toStage");
                    if (from != null && !ids.contains(from.toString())) {
                        errors.add("Transición referencia etapa origen inexistente: " + from);
                    }
                    if (to != null && !ids.contains(to.toString())) {
                        errors.add("Transición referencia etapa destino inexistente: " + to);
                    }
                    validateActionTypes(transition.get("actions"), errors);
                }
            }
        }
        validateActionTypes(config.get("globalActions"), errors);
        for (Object s : stages) {
            if (s instanceof Map<?, ?> stage) {
                validateActionTypes(stage.get("entryActions"), errors);
                validateActionTypes(stage.get("exitActions"), errors);
            }
        }
    }

    private static final java.util.Set<String> ALLOWED_ACTION_TYPES = java.util.Set.of(
            "NOTIFY", "CREATE_TASK", "WEBHOOK", "UPDATE_FIELD",
            "CREATE_RECORD", "CALL_API", "RUN_WORKFLOW");

    private void validateActionTypes(Object actionsRaw, List<String> errors) {
        if (!(actionsRaw instanceof List<?> actions)) {
            return;
        }
        for (Object a : actions) {
            if (a instanceof Map<?, ?> action && action.get("type") != null) {
                String type = action.get("type").toString().toUpperCase();
                if (!ALLOWED_ACTION_TYPES.contains(type)) {
                    errors.add("Tipo de acción no soportado en Fase 1: '" + action.get("type") + "'");
                }
            }
        }
    }

    private void validatePlanoBasic(Map<String, Object> config, List<String> errors) {
        if (!(config.get("layers") instanceof List<?> layers) || layers.isEmpty()) {
            errors.add("Plano debe tener al menos una capa");
            return;
        }
        java.util.Set<String> layerIds = new java.util.HashSet<>();
        for (int i = 0; i < layers.size(); i++) {
            if (!(layers.get(i) instanceof Map<?, ?> layer)) {
                errors.add("Layer[" + i + "] debe ser un objeto");
                continue;
            }
            Object id = layer.get("id");
            if (id == null || id.toString().isBlank()) {
                errors.add("Layer[" + i + "] debe tener id");
            } else if (!layerIds.add(id.toString())) {
                errors.add("Layer ID duplicado: " + id);
            }
        }
    }

    private void validateDashboardBasic(Map<String, Object> config, List<String> warnings) {
        if (!(config.get("widgets") instanceof List<?> widgets) || widgets.isEmpty()) {
            warnings.add("Dashboard sin widgets");
        }
    }

    private void validateFormBasic(Map<String, Object> config, List<String> errors) {
        if (config.get("entityName") == null) {
            errors.add("entityName es requerido");
        }
        if (config.get("jsonSchema") == null) {
            errors.add("jsonSchema es requerido");
        }
    }

    private void validateWorkflowBasic(Map<String, Object> config, List<String> errors) {
        if (config.get("trigger") == null) {
            errors.add("Workflow debe tener trigger");
        }
    }
}
