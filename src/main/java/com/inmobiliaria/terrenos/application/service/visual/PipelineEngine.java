package com.inmobiliaria.terrenos.application.service.visual;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import com.inmobiliaria.terrenos.application.port.in.SincronizarContadoresProyectoUseCase;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.shared.exception.BusinessException;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Motor de ejecución del Pipeline Comercial.
 * Interpreta la configuración visual y ejecuta transiciones con acciones.
 *
 * @author Kevin
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PipelineEngine implements PipelineExecuteUseCase {

    private final ObjectMapper objectMapper;
    private final TerrenoRepository terrenoRepository;
    private final SincronizarContadoresProyectoUseCase proyectoContadorService;
    private final ActionExecutorRegistry actionExecutorRegistry;
    private final JsonLogicEvaluator jsonLogicEvaluator;

    @Override
    public TransitionResult executeTransition(
            String entityType,
            Long entityId,
            String fromStage,
            String toStage,
            PipelineVisualConfig config,
            ExecutionContext context) {

        log.info("[Pipeline] Ejecutando transición: tenant={}, entityType={}, entityId={}, from={}, to={}",
                context.tenantId(), entityType, entityId, fromStage, toStage);

        List<ExecutedAction> executedActions = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (config == null || config.getStages() == null || config.getStages().isEmpty()) {
            return new TransitionResult(false, fromStage, fromStage, new ExecutedAction[0],
                    new String[]{"El pipeline configurado no tiene etapas definidas"}, new String[0]);
        }

        try {
            // 0. La etapa origen declarada debe coincidir con el estado actual (TERRENO)
            if ("TERRENO".equalsIgnoreCase(entityType) && fromStage != null) {
                Terreno actual = terrenoRepository
                        .findByIdAndTenantIdAndDeletedFalse(entityId, context.tenantId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Terreno no encontrado con id: " + entityId));
                if (!actual.getEstado().name().equalsIgnoreCase(fromStage)) {
                    return new TransitionResult(false, actual.getEstado().name(), fromStage,
                            new ExecutedAction[0],
                            new String[]{"La etapa actual del terreno es '" + actual.getEstado().name()
                                    + "', no '" + fromStage + "'"},
                            new String[0]);
                }
            }

            // 1. Validar que la transición existe y está permitida
            TransitionValidationResult validation = validateTransition(config, fromStage, toStage, entityType, entityId, context);
            warnings.addAll(validation.warnings());
            if (!validation.valid()) {
                return new TransitionResult(false, fromStage, fromStage,
                        new ExecutedAction[0],
                        validation.errors().toArray(new String[0]),
                        warnings.toArray(new String[0]));
            }

            // 2. Ejecutar exit actions del stage origen
            executeStageActions(config, fromStage, "exit", entityType, entityId, context, executedActions, errors, warnings);

            // 3. Ejecutar acciones específicas de la transición
            executeTransitionActions(config, fromStage, toStage, entityType, entityId, context, executedActions, errors, warnings);

            // 4. Ejecutar entry actions del stage destino
            executeStageActions(config, toStage, "entry", entityType, entityId, context, executedActions, errors, warnings);

            // 5. Actualizar estado de la entidad en BD
            String newStage = updateEntityState(entityType, entityId, toStage, context);

            // 6. Ejecutar acciones globales
            executeGlobalActions(config, entityType, entityId, context, executedActions, errors, warnings);

            boolean success = errors.isEmpty();
            log.info("[Pipeline] Transición completada: success={}, newStage={}, actions={}, errors={}",
                    success, newStage, executedActions.size(), errors.size());

            return new TransitionResult(success, newStage, fromStage,
                    executedActions.toArray(new ExecutedAction[0]),
                    errors.toArray(new String[0]),
                    warnings.toArray(new String[0]));

        } catch (BusinessException e) {
            // Falla de acción bloqueante: el error ya está registrado en errors.
            log.error("[Pipeline] Transición abortada: {}", e.getMessage());
            return new TransitionResult(false, fromStage, fromStage,
                    executedActions.toArray(new ExecutedAction[0]),
                    errors.toArray(new String[0]),
                    warnings.toArray(new String[0]));
        } catch (Exception e) {
            log.error("[Pipeline] Error inesperado en transición: ", e);
            errors.add("Error interno: " + e.getMessage());
            return new TransitionResult(false, fromStage, fromStage,
                    executedActions.toArray(new ExecutedAction[0]),
                    errors.toArray(new String[0]),
                    warnings.toArray(new String[0]));
        }
    }

    private TransitionValidationResult validateTransition(
            PipelineVisualConfig config,
            String fromStage,
            String toStage,
            String entityType,
            Long entityId,
            ExecutionContext context) {

        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // Verificar que ambos stages existen
        boolean fromExists = config.getStages().stream().anyMatch(s -> s.getId().equals(fromStage));
        boolean toExists = config.getStages().stream().anyMatch(s -> s.getId().equals(toStage));

        if (!fromExists) errors.add("Stage origen no existe: " + fromStage);
        if (!toExists) errors.add("Stage destino no existe: " + toStage);

        // Verificar transición permitida
        boolean transitionAllowed = config.getTransitions().stream()
                .anyMatch(t -> t.getFromStage().equals(fromStage) && t.getToStage().equals(toStage));

        if (!transitionAllowed) {
            errors.add("Transición no permitida: " + fromStage + " -> " + toStage);
        }

        // Validar reglas de transición
        PipelineVisualConfig.TransitionConfig transition = config.getTransitions().stream()
                .filter(t -> t.getFromStage().equals(fromStage) && t.getToStage().equals(toStage))
                .findFirst().orElse(null);

        // Reglas de salida (origen), condiciones de la transición y de entrada (destino)
        PipelineVisualConfig.StageConfig fromStageCfg = config.getStages().stream()
                .filter(s -> s.getId().equals(fromStage)).findFirst().orElse(null);
        PipelineVisualConfig.StageConfig toStageCfg = config.getStages().stream()
                .filter(s -> s.getId().equals(toStage)).findFirst().orElse(null);
        if (fromStageCfg != null) {
            evaluateRules(fromStageCfg.getExitRules(), entityType, entityId, context, errors, warnings);
        }
        if (transition != null) {
            evaluateRules(transition.getConditions(), entityType, entityId, context, errors, warnings);
        }
        if (toStageCfg != null) {
            evaluateRules(toStageCfg.getEntryRules(), entityType, entityId, context, errors, warnings);

            // Campos requeridos por la etapa destino (contexto libre + entidad)
            if (toStageCfg.getRequiredFields() != null) {
                Object entityData = getEntityData(entityType, entityId, context);
                if (entityData instanceof Map<?, ?> data) {
                    for (String field : toStageCfg.getRequiredFields()) {
                        Object value = data.get(field);
                        if (value == null || (value instanceof String str && str.isBlank())) {
                            errors.add("La etapa destino '" + toStage + "' requiere el campo '" + field + "'");
                        }
                    }
                }
            }

            // Límite WIP de la etapa destino (solo TERRENO, contra su estado real)
            if ("TERRENO".equalsIgnoreCase(entityType) && toStageCfg.getWipLimit() != null && toStageCfg.getWipLimit() > 0) {
                try {
                    EstadoTerreno estadoDestino = EstadoTerreno.valueOf(mapStageToEntityState(entityType, toStage));
                    long count = terrenoRepository
                            .findByTenantIdAndEstadoAndDeletedFalse(context.tenantId(), estadoDestino)
                            .size();
                    if (count >= toStageCfg.getWipLimit()) {
                        errors.add("La etapa '" + toStage + "' alcanzó su límite WIP ("
                                + toStageCfg.getWipLimit() + ")");
                    }
                } catch (IllegalArgumentException ignored) {
                    // El stage no mapea a EstadoTerreno: el WIP no aplica en Fase 1
                }
            }
        }

        return new TransitionValidationResult(errors.isEmpty(), errors, warnings);
    }

    private void evaluateRules(List<PipelineVisualConfig.RuleConfig> rules, String entityType, Long entityId,
                               ExecutionContext context, List<String> errors, List<String> warnings) {
        if (rules == null) {
            return;
        }
        for (PipelineVisualConfig.RuleConfig rule : rules) {
            if (rule.getExpression() == null) {
                continue;
            }
            try {
                Object entityData = getEntityData(entityType, entityId, context);
                boolean result = jsonLogicEvaluator.evaluate(rule.getExpression(), entityData);
                if (!result) {
                    String msg = rule.getErrorMessage() != null ? rule.getErrorMessage() :
                            "Regla fallida: " + rule.getId();
                    if ("ERROR".equalsIgnoreCase(String.valueOf(rule.getSeverity()))) {
                        errors.add(msg);
                    } else {
                        warnings.add(msg);
                    }
                }
            } catch (Exception e) {
                errors.add("Error evaluando regla " + rule.getId() + ": " + e.getMessage());
            }
        }
    }

    private void executeStageActions(
            PipelineVisualConfig config,
            String stageId,
            String actionType, // "entry" o "exit"
            String entityType,
            Long entityId,
            ExecutionContext context,
            List<ExecutedAction> executedActions,
            List<String> errors,
            List<String> warnings) {

        PipelineVisualConfig.StageConfig stage = config.getStages().stream()
                .filter(s -> s.getId().equals(stageId))
                .findFirst().orElse(null);

        if (stage == null) return;

        List<PipelineVisualConfig.ActionConfig> actions = "entry".equals(actionType)
                ? stage.getEntryActions() : stage.getExitActions();

        if (actions != null) {
            for (PipelineVisualConfig.ActionConfig action : actions) {
                executeAction(action, entityType, entityId, context, executedActions, errors, warnings);
            }
        }
    }

    private void executeTransitionActions(
            PipelineVisualConfig config,
            String fromStage,
            String toStage,
            String entityType,
            Long entityId,
            ExecutionContext context,
            List<ExecutedAction> executedActions,
            List<String> errors,
            List<String> warnings) {

        PipelineVisualConfig.TransitionConfig transition = config.getTransitions().stream()
                .filter(t -> t.getFromStage().equals(fromStage) && t.getToStage().equals(toStage))
                .findFirst().orElse(null);

        if (transition != null && transition.getActions() != null) {
            for (PipelineVisualConfig.ActionConfig action : transition.getActions()) {
                executeAction(action, entityType, entityId, context, executedActions, errors, warnings);
            }
        }
    }

    private void executeGlobalActions(
            PipelineVisualConfig config,
            String entityType,
            Long entityId,
            ExecutionContext context,
            List<ExecutedAction> executedActions,
            List<String> errors,
            List<String> warnings) {

        if (config.getGlobalActions() != null) {
            for (PipelineVisualConfig.ActionConfig action : config.getGlobalActions()) {
                executeAction(action, entityType, entityId, context, executedActions, errors, warnings);
            }
        }
    }

    private void executeAction(
            PipelineVisualConfig.ActionConfig action,
            String entityType,
            Long entityId,
            ExecutionContext context,
            List<ExecutedAction> executedActions,
            List<String> errors,
            List<String> warnings) {

        // Evaluar condición de la acción
        if (action.getConditions() != null) {
            try {
                Object entityData = getEntityData(entityType, entityId, context);
                boolean shouldExecute = jsonLogicEvaluator.evaluate(action.getConditions(), entityData);
                if (!shouldExecute) {
                    log.debug("[Pipeline] Acción saltada por condición: {}", action.getId());
                    return;
                }
            } catch (Exception e) {
                log.warn("[Pipeline] Error evaluando condición de acción {}: {}", action.getId(), e.getMessage());
            }
        }

        // Ejecutar via registry
        boolean blocking = action.getBlocking() == null || action.getBlocking();
        ActionExecutorRegistry.ActionExecutor executor = actionExecutorRegistry.getExecutor(action.getType());
        if (executor == null) {
            String error = "No hay executor para tipo de acción: " + action.getType();
            executedActions.add(new ExecutedAction(action.getId(), action.getType(), false, null, error));
            if (blocking) {
                errors.add(error);
                throw new BusinessException("Acción bloqueante falló: " + error);
            }
            warnings.add(error);
            return;
        }

        try {
            log.debug("[Pipeline] Ejecutando acción: {} (type={})", action.getId(), action.getType());
            Object result = executor.execute(action, entityType, entityId, context);
            executedActions.add(new ExecutedAction(action.getId(), action.getType(), true,
                    result != null ? objectMapper.writeValueAsString(result) : null, null));
        } catch (Exception e) {
            String error = "Error ejecutando acción " + action.getId() + ": " + e.getMessage();
            log.error("[Pipeline] {}", error, e);
            executedActions.add(new ExecutedAction(action.getId(), action.getType(), false, null, error));

            if (blocking) {
                errors.add(error);
                throw new BusinessException("Acción bloqueante falló: " + error);
            }
            warnings.add(error + " (acción no bloqueante, la transición continúa)");
        }
    }

    private String updateEntityState(String entityType, Long entityId, String newStage, ExecutionContext context) {
        // Mapear stage del pipeline a estado de entidad
        String entityState = mapStageToEntityState(entityType, newStage);

        switch (entityType.toUpperCase()) {
            case "TERRENO": {
                Terreno terreno = terrenoRepository
                        .findByIdAndTenantIdAndDeletedFalse(entityId, context.tenantId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Terreno no encontrado con id: " + entityId));
                terreno.cambiarEstadoValidado(EstadoTerreno.valueOf(entityState));
                terrenoRepository.save(terreno);
                if (terreno.getProyectoId() != null) {
                    proyectoContadorService.sincronizarContadores(terreno.getProyectoId());
                }
                return terreno.getEstado().name();
            }

            case "VENTA":
            case "APARTADO":
            case "COTIZACION":
                // Fase 1: el cambio de estado físico solo está implementado para TERRENO;
                // estos tipos se mueven vía sus servicios de dominio (apartado/venta).
                log.warn("[Pipeline] {}: estado devuelto sin persistir en Fase 1 ({})", entityType, entityState);
                return entityState;

            default:
                log.warn("[Pipeline] Tipo de entidad no soportado para cambio de estado: {}", entityType);
                return newStage;
        }
    }

    private String mapStageToEntityState(String entityType, String stageId) {
        // Convención: stageId en UPPER_SNAKE_CASE = Estado enum
        // Ej: "apartado" -> "APARTADO", "en_venta" -> "EN_VENTA"
        return stageId.toUpperCase().replace("-", "_");
    }

    private Object getEntityData(String entityType, Long entityId, ExecutionContext context) {
        // Datos planos de la entidad (para JSONLogic) + contexto libre del cliente.
        Map<String, Object> data = new LinkedHashMap<>();
        try {
            if ("TERRENO".equalsIgnoreCase(entityType)) {
                terrenoRepository.findByIdAndTenantIdAndDeletedFalse(entityId, context.tenantId())
                        .ifPresent(t -> {
                            Map<String, Object> entity = new LinkedHashMap<>();
                            entity.put("entityId", t.getId());
                            entity.put("estado", t.getEstado().name());
                            entity.put("numeroLote", t.getNumeroLote());
                            entity.put("manzana", t.getManzana());
                            entity.put("area", t.getArea());
                            entity.put("precioBase", t.getPrecioBase());
                            entity.put("precioFinal", t.getPrecioFinal());
                            entity.put("precioTotal", t.getPrecioFinal());
                            entity.put("proyectoId", t.getProyectoId());
                            entity.put("faseId", t.getFaseId());
                            entity.put("observaciones", t.getObservaciones());
                            data.putAll(entity);
                            data.put("entity", entity);
                        });
            }
        } catch (Exception e) {
            log.warn("[Pipeline] No se pudo obtener datos de entidad: {}", e.getMessage());
        }
        if (context != null && context.data() != null) {
            context.data().forEach(data::putIfAbsent);
        }
        return data;
    }

    // ===== HELPER RECORDS =====

    private record TransitionValidationResult(boolean valid, List<String> errors, List<String> warnings) {}
}