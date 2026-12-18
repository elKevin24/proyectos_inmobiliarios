package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

/**
 * Registry de executors para acciones de pipeline.
 *
 * @author Kevin
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ActionExecutorRegistry {

    private final Map<String, ActionExecutor> executors = new HashMap<>();

    // Inyectar executors específicos
    private final NotifyActionExecutor notifyExecutor;
    private final CreateTaskActionExecutor createTaskExecutor;
    private final WebhookActionExecutor webhookExecutor;
    private final UpdateFieldActionExecutor updateFieldExecutor;
    private final CreateRecordActionExecutor createRecordExecutor;

    @PostConstruct
    public void init() {
        register("NOTIFY", notifyExecutor);
        register("CREATE_TASK", createTaskExecutor);
        register("WEBHOOK", webhookExecutor);
        register("CALL_API", webhookExecutor);
        register("UPDATE_FIELD", updateFieldExecutor);
        register("CREATE_RECORD", createRecordExecutor);
        // RUN_WORKFLOW: disponible en Fase 5 (Workflow Builder); sin executor a propósito

        log.info("[ActionExecutorRegistry] Registrados {} executors: {}",
                executors.size(), executors.keySet());
    }

    public void register(String actionType, ActionExecutor executor) {
        executors.put(actionType.toUpperCase(), executor);
    }

    public ActionExecutor getExecutor(String actionType) {
        return executors.get(actionType.toUpperCase());
    }

    /**
     * Interfaz funcional para executors.
     */
    @FunctionalInterface
    public interface ActionExecutor {
        Object execute(
                PipelineVisualConfig.ActionConfig action,
                String entityType,
                Long entityId,
                PipelineExecuteUseCase.ExecutionContext context) throws Exception;
    }
}