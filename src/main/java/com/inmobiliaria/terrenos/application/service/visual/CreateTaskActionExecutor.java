package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Executor para acción CREATE_TASK (crear tarea en CRM).
 *
 * @author Kevin
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CreateTaskActionExecutor implements ActionExecutorRegistry.ActionExecutor {

    // private final TaskService taskService; // TODO: Inyectar cuando exista

    @Override
    public Object execute(
            PipelineVisualConfig.ActionConfig action,
            String entityType,
            Long entityId,
            PipelineExecuteUseCase.ExecutionContext context) {

        log.info("[CreateTaskExecutor] Creando tarea: actionId={}, entityType={}, entityId={}",
                action.getId(), entityType, entityId);

        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) action.getParams();
        if (params == null) {
            throw new IllegalArgumentException("Params requeridos para acción CREATE_TASK");
        }

        String title = (String) params.get("title");
        String description = (String) params.get("description");
        String assignee = (String) params.get("assignee"); // "CURRENT_USER" o email
        String dueDate = (String) params.get("dueDate"); // ISO8601 o expresión
        Integer priority = (Integer) params.get("priority");

        // Resolver assignee
        String resolvedAssignee = "CURRENT_USER".equals(assignee) ? context.userEmail() : assignee;

        // TODO: Implementar cuando exista TaskService
        // Task tarea = taskService.crear(TaskRequest.builder()
        //     .titulo(resolveTemplate(title, entityType, entityId, context))
        //     .descripcion(resolveTemplate(description, entityType, entityId, context))
        //     .asignadoA(resolvedAssignee)
        //     .fechaVencimiento(parseDate(dueDate))
        //     .prioridad(priority != null ? priority : 3)
        //     .entidadRelacionada(entityType + ":" + entityId)
        //     .build());

        log.warn("[CreateTaskExecutor] TaskService no implementado aún - simulando creación");
        return Map.of(
                "created", true,
                "title", title,
                "assignee", resolvedAssignee,
                "entityRef", entityType + ":" + entityId
        );
    }

    private String resolveTemplate(String template, String entityType, Long entityId, PipelineExecuteUseCase.ExecutionContext context) {
        if (template == null) return null;
        return template
                .replace("{{entityType}}", entityType)
                .replace("{{entityId}}", entityId.toString())
                .replace("{{tenantId}}", context.tenantId().toString())
                .replace("{{userEmail}}", context.userEmail())
                .replace("{{correlationId}}", context.correlationId());
    }
}