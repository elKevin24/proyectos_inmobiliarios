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
 * Configuración visual del Workflow Builder (Automatizaciones).
 *
 * @author Kevin
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Configuración visual del Workflow Builder")
public class WorkflowVisualConfig {

    @Schema(description = "Versión del schema", example = "1", defaultValue = "1")
    @Builder.Default
    private Integer version = 1;

    @NotBlank @Size(max = 100)
    @Schema(description = "ID único del workflow", example = "apartado-vencimiento", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    @NotBlank @Size(max = 200)
    @Schema(description = "Nombre visible", example = "Notificar Apartado por Vencer", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Size(max = 500)
    @Schema(description = "Descripción")
    private String description;

    @Schema(description = "Habilitado")
    @Builder.Default
    private Boolean enabled = true;

    @Schema(description = "Etiquetas para categorización")
    private List<String> tags;

    @NotNull
    @Valid
    @Schema(description = "Nodo trigger (inicio)", requiredMode = Schema.RequiredMode.REQUIRED)
    private TriggerNodeConfig trigger;

    @Valid
    @Schema(description = "Nodos de acción")
    private List<@Valid ActionNodeConfig> actions;

    @Valid
    @Schema(description = "Nodos de condición (IF/ELSE)")
    private List<@Valid ConditionNodeConfig> conditions;

    @Valid
    @Schema(description = "Conexiones entre nodos (edges)")
    private List<@Valid EdgeConfig> edges;

    @Valid
    @Schema(description = "Configuración de ejecución")
    private ExecutionConfig execution;

    @Valid
    @Schema(description = "Configuración de UI")
    private UiConfig ui;

    // ===== NODE CONFIGS =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de nodo trigger")
    public static class TriggerNodeConfig {
        @NotBlank @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$")
        @Schema(description = "ID único del nodo", example = "trigger-1", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @NotNull
        @Schema(description = "Tipo de trigger", allowableValues = {
            "stage_change",      // Cambio de etapa en pipeline
            "field_change",      // Cambio de campo específico
            "date_cron",         // Programado (cron expression)
            "webhook",           // Webhook entrante
            "manual",            // Disparo manual
            "record_created",    // Creación de registro
            "record_updated",    // Actualización de registro
            "record_deleted"     // Eliminación de registro
        }, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @Schema(description = "Configuración específica por tipo")
        @Valid
        private Object config;

        @Schema(description = "Filtros adicionales (JSONLogic)")
        private Object filters;

        @Schema(description = "Posición en canvas (x, y)")
        private NodePosition position;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de nodo acción")
    public static class ActionNodeConfig {
        @NotBlank @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$")
        @Schema(description = "ID único", example = "notify-client", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @NotNull
        @Schema(description = "Tipo de acción", allowableValues = {
            "notify",            // Notificación (email, push, SMS)
            "create_task",       // Crear tarea en CRM
            "update_field",      // Actualizar campo de entidad
            "create_record",     // Crear nuevo registro
            "webhook",           // Llamar webhook externo
            "call_api",          // Llamar API interna
            "run_workflow",      // Disparar otro workflow
            "delay",             // Esperar tiempo
            "log"                // Log personalizado
        }, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @Schema(description = "Configuración específica")
        @Valid
        private Object config;

        @Schema(description = "Condición para ejecutar (JSONLogic)")
        private Object condition;

        @Schema(description = "Reintentar en fallo")
        @Builder.Default
        private Boolean retryable = false;

        @Schema(description = "Máx reintentos")
        @Builder.Default
        private Integer maxRetries = 3;

        @Schema(description = "Backoff en segundos")
        @Builder.Default
        private Integer backoffSeconds = 60;

        @Schema(description = "Continuar workflow si falla (no blocking)")
        @Builder.Default
        private Boolean continueOnFailure = false;

        @Schema(description = "Posición en canvas")
        private NodePosition position;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de nodo condición (IF/ELSE/SWITCH)")
    public static class ConditionNodeConfig {
        @NotBlank @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$")
        @Schema(description = "ID único", example = "check-amount", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @NotNull
        @Schema(description = "Tipo", allowableValues = {"if", "switch"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @Schema(description = "Expresión JSONLogic para IF")
        private Object expression;

        @Schema(description = "Casos para SWITCH (valor -> nodeId)")
        private Map<String, String> cases;

        @Schema(description = "Nodo por defecto (ELSE/default)")
        private String defaultCase;

        @Schema(description = "Posición en canvas")
        private NodePosition position;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Conexión entre nodos")
    public static class EdgeConfig {
        @NotBlank @Schema(description = "ID único", example = "edge-1", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @NotBlank @Schema(description = "Nodo origen", example = "trigger-1", requiredMode = Schema.RequiredMode.REQUIRED)
        private String source;

        @NotBlank @Schema(description = "Nodo destino", example = "notify-client", requiredMode = Schema.RequiredMode.REQUIRED)
        private String target;

        @Schema(description = "Handle origen (para condiciones)")
        private String sourceHandle;

        @Schema(description = "Handle destino")
        private String targetHandle;

        @Schema(description = "Etiqueta en la flecha")
        private String label;

        @Schema(description = "Estilo", allowableValues = {"solid", "dashed", "dotted"})
        @Builder.Default
        private String style = "solid";
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Posición en canvas React Flow")
    public static class NodePosition {
        @Schema(description = "X en px", example = "100")
        private Double x;

        @Schema(description = "Y en px", example = "200")
        private Double y;
    }

    // ===== EXECUTION CONFIG =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de ejecución")
    public static class ExecutionConfig {
        @Schema(description = "Timeout total en segundos")
        @Builder.Default
        private Integer timeoutSeconds = 300;

        @Schema(description = "Modo concurrencia", allowableValues = {"sequential", "parallel", "queue"})
        @Builder.Default
        private String concurrency = "sequential";

        @Schema(description = "Máx ejecuciones concurrentes")
        @Builder.Default
        private Integer maxConcurrent = 1;

        @Schema(description = "Idempotency key template (ej: {{trigger.entityId}}-{{trigger.timestamp}})")
        private String idempotencyKey;

        @Schema(description = "Reintentar workflow fallido automáticamente")
        @Builder.Default
        private Boolean autoRetry = false;

        @Schema(description = "Máx reintentos workflow")
        @Builder.Default
        private Integer maxWorkflowRetries = 3;

        @Schema(description = "Dead letter queue habilitado")
        @Builder.Default
        private Boolean deadLetterQueue = true;

        @Schema(description = "Métricas habilitadas")
        @Builder.Default
        private Boolean metrics = true;
    }

    // ===== UI CONFIG =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de UI del builder")
    public static class UiConfig {
        @Schema(description = "Zoom inicial")
        @Builder.Default
        private Double zoom = 1.0;

        @Schema(description = "Grid snap")
        @Builder.Default
        private Boolean gridSnap = true;

        @Schema(description = "Tamaño grid")
        @Builder.Default
        private Integer gridSize = 20;

        @Schema(description = "Mostrar mini-mapa")
        @Builder.Default
        private Boolean miniMap = true;

        @Schema(description = "Controles de zoom visibles")
        @Builder.Default
        private Boolean zoomControls = true;

        @Schema(description = "Panel de nodos a la izquierda")
        @Builder.Default
        private Boolean nodesPanelLeft = true;

        @Schema(description = "Tema", allowableValues = {"light", "dark", "auto"})
        @Builder.Default
        private String theme = "auto";
    }
}