package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;

/**
 * Caso de uso para ejecutar transiciones de pipeline.
 *
 * @author Kevin
 * @version 1.0.0
 */
public interface PipelineExecuteUseCase {

    /**
     * Ejecuta una transición de etapa en el pipeline.
     *
     * @param entityType    Tipo de entidad (TERRRENO, COTIZACION, APARTADO, VENTA)
     * @param entityId      ID de la entidad
     * @param fromStage     Stage origen
     * @param toStage       Stage destino
     * @param config        Configuración del pipeline
     * @param context       Contexto de ejecución (usuario, tenant, correlationId)
     * @return Resultado de la transición
     */
    TransitionResult executeTransition(
            String entityType,
            Long entityId,
            String fromStage,
            String toStage,
            PipelineVisualConfig config,
            ExecutionContext context);

    /**
     * Contexto de ejecución. {@code data} lleva el contexto libre del
     * cliente (ej. datos del apartado al arrastrar en el Kanban);
     * nunca es null.
     */
    record ExecutionContext(
            Long tenantId,
            Long userId,
            String userEmail,
            String correlationId,
            String ipAddress,
            String userAgent,
            java.util.Map<String, Object> data
    ) {
        public ExecutionContext {
            if (data == null) {
                data = java.util.Map.of();
            }
        }

        /** Constructor sin datos libres (compatibilidad). */
        public ExecutionContext(Long tenantId, Long userId, String userEmail, String correlationId,
                                String ipAddress, String userAgent) {
            this(tenantId, userId, userEmail, correlationId, ipAddress, userAgent, java.util.Map.of());
        }
    }

    /**
     * Resultado de la transición.
     */
    record TransitionResult(
            boolean success,
            String newStage,
            String previousStage,
            ExecutedAction[] executedActions,
            String[] errors,
            String[] warnings
    ) {}

    /**
     * Acción ejecutada.
     */
    record ExecutedAction(
            String actionId,
            String actionType,
            boolean success,
            String result,
            String error
    ) {}
}