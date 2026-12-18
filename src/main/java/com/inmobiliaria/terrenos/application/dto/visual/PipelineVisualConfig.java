package com.inmobiliaria.terrenos.application.dto.visual;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Configuración visual del Pipeline Comercial (Kanban).
 * Define stages, transitions, actions y reglas de negocio.
 *
 * @author Kevin
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Configuración visual del Pipeline Comercial")
public class PipelineVisualConfig {

    @Schema(description = "Versión del schema", example = "1", defaultValue = "1")
    @Builder.Default
    private Integer version = 1;

    @NotNull(message = "Debe haber al menos una etapa")
    @Size(min = 2, message = "Mínimo 2 etapas requeridas")
    @Valid
    @Schema(description = "Etapas del pipeline (columnas del Kanban)", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<@Valid StageConfig> stages;

    @Valid
    @Schema(description = "Transiciones permitidas entre etapas (flechas)")
    private List<@Valid TransitionConfig> transitions;

    @Valid
    @Schema(description = "Acciones globales (se ejecutan en cualquier transición)")
    private List<@Valid ActionConfig> globalActions;

    @Schema(description = "Configuración de UI del Kanban")
    @Valid
    private KanbanUiConfig uiConfig;

    @Schema(description = "Reglas de negocio globales (JSONLogic)")
    private Object globalRules;

    // ===== NESTED CONFIG CLASSES =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de una etapa (columna Kanban)")
    public static class StageConfig {
        @NotBlank(message = "ID de etapa es obligatorio")
        @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$", message = "ID debe ser alfanumérico, guiones o underscore, sin espacios")
        @Schema(description = "ID único de la etapa (slug)", example = "cotizacion", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @NotBlank(message = "Nombre de etapa es obligatorio")
        @Size(max = 50, message = "Nombre máx 50 caracteres")
        @Schema(description = "Nombre visible", example = "Cotización", requiredMode = Schema.RequiredMode.REQUIRED)
        private String name;

        @NotNull(message = "Orden es obligatorio")
        @Min(0)
        @Schema(description = "Orden visual (0 = primera columna)", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer order;

        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color debe ser hexadecimal #RRGGBB")
        @Schema(description = "Color de la columna", example = "#3B82F6", defaultValue = "#6B7280")
        @Builder.Default
        private String color = "#6B7280";

        @Schema(description = "Icono (lucide-react name)", example = "file-text")
        private String icon;

        @Schema(description = "Descripción corta", example = "Presupuestos enviados a clientes")
        private String description;

        @Schema(description = "Límite de cards en esta columna (WIP limit)")
        @Min(0)
        private Integer wipLimit;

        @Valid
        @Schema(description = "Acciones al ENTRAR a esta etapa")
        private List<@Valid ActionConfig> entryActions;

        @Valid
        @Schema(description = "Acciones al SALIR de esta etapa")
        private List<@Valid ActionConfig> exitActions;

        @Valid
        @Schema(description = "Reglas de validación para entrar (JSONLogic)")
        private List<@Valid RuleConfig> entryRules;

        @Valid
        @Schema(description = "Reglas de validación para salir (JSONLogic)")
        private List<@Valid RuleConfig> exitRules;

        @Schema(description = "Campos requeridos para mover card a esta etapa")
        private List<String> requiredFields;

        @Schema(description = "Si la etapa es final (no se puede mover más adelante)")
        @Builder.Default
        private Boolean isFinal = false;

        @Schema(description = "Si la etapa es inicial (cards nuevos aparecen aquí)")
        @Builder.Default
        private Boolean isInitial = false;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de transición entre etapas")
    public static class TransitionConfig {
        @NotBlank(message = "ID de transición es obligatorio")
        @Schema(description = "ID único", example = "cotizacion-a-apartado", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @NotBlank(message = "Stage origen es obligatorio")
        @Schema(description = "Stage origen (id)", example = "cotizacion", requiredMode = Schema.RequiredMode.REQUIRED)
        private String fromStage;

        @NotBlank(message = "Stage destino es obligatorio")
        @Schema(description = "Stage destino (id)", example = "apartado", requiredMode = Schema.RequiredMode.REQUIRED)
        private String toStage;

        @Schema(description = "Etiqueta del botón/flecha", example = "Apartar")
        private String label;

        @Schema(description = "Icono de la transición", example = "arrow-right")
        private String icon;

        @Valid
        @Schema(description = "Acciones específicas de esta transición")
        private List<@Valid ActionConfig> actions;

        @Valid
        @Schema(description = "Condiciones para permitir transición (JSONLogic)")
        private List<@Valid RuleConfig> conditions;

        @Schema(description = "Confirmación requerida antes de ejecutar")
        @Builder.Default
        private Boolean requiresConfirmation = false;

        @Schema(description = "Mensaje de confirmación", example = "¿Confirmar apartado del lote?")
        private String confirmationMessage;

        @Schema(description = "Estilo visual de la flecha")
        @Builder.Default
        private String style = "solid"; // solid, dashed, dotted
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de acción ejecutable")
    public static class ActionConfig {
        @NotBlank(message = "Tipo de acción es obligatorio")
        @Schema(description = "Tipo de acción", example = "NOTIFY", allowableValues = {
            "NOTIFY",           // Enviar notificación (email/push)
            "CREATE_TASK",      // Crear tarea en CRM
            "WEBHOOK",          // Llamar webhook externo
            "UPDATE_FIELD",     // Actualizar campo de la entidad
            "CREATE_RECORD",    // Crear registro relacionado
            "CALL_API",         // Llamar API interna/externa
            "RUN_WORKFLOW"      // Disparar workflow
        }, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @NotBlank(message = "ID de acción es obligatorio")
        @Schema(description = "ID único de la acción", example = "notify-client-apartado", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @Schema(description = "Nombre legible", example = "Notificar cliente por email")
        private String name;

        @Schema(description = "Parámetros de la acción (varía por tipo)", implementation = Object.class)
        private Object params;

        @Schema(description = "Condiciones para ejecutar (JSONLogic)")
        private Object conditions;

        @Schema(description = "Orden de ejecución", example = "1")
        @Builder.Default
        private Integer order = 0;

        @Schema(description = "Si fallar esta acción detiene la transición")
        @Builder.Default
        private Boolean blocking = true;

        @Schema(description = "Reintento en caso de fallo")
        @Builder.Default
        private Boolean retryable = false;

        @Schema(description = "Máximo reintentos")
        @Builder.Default
        private Integer maxRetries = 3;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de regla/condición (JSONLogic)")
    public static class RuleConfig {
        @NotBlank(message = "ID de regla es obligatorio")
        @Schema(description = "ID único", example = "min-apartado-amount", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @Schema(description = "Descripción legible", example = "El apartado debe tener monto > 0")
        private String description;

        @NotNull(message = "Expresión JSONLogic es obligatoria")
        @Schema(description = "Expresión JSONLogic", example = "{\"var\": \"entity.montoApartado\"}", requiredMode = Schema.RequiredMode.REQUIRED)
        private Object expression;

        @Schema(description = "Mensaje de error si falla", example = "El monto del apartado debe ser mayor a 0")
        private String errorMessage;

        @Schema(description = "Severidad", allowableValues = {"ERROR", "WARNING", "INFO"})
        @Builder.Default
        private String severity = "ERROR";
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de UI del Kanban")
    public static class KanbanUiConfig {
        @Schema(description = "Mostrar contador de cards por columna")
        @Builder.Default
        private Boolean showCardCount = true;

        @Schema(description = "Mostrar avatar del responsable en cards")
        @Builder.Default
        private Boolean showAssignee = true;

        @Schema(description = "Campos visibles en card (compact view)")
        private List<String> cardFields;

        @Schema(description = "Campos en vista detalle de card")
        private List<String> detailFields;

        @Schema(description = "Agrupar por campo adicional (ej. vendedor)")
        private String groupBy;

        @Schema(description = "Permitir drag-drop entre columnas")
        @Builder.Default
        private Boolean dragDropEnabled = true;

        @Schema(description = "Auto-scroll al arrastrar cerca del borde")
        @Builder.Default
        private Boolean autoScroll = true;

        @Schema(description = "Animaciones habilitadas")
        @Builder.Default
        private Boolean animations = true;

        @Schema(description = "Tema de colores", allowableValues = {"default", "dark", "high-contrast"})
        @Builder.Default
        private String theme = "default";
    }
}