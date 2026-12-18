package com.inmobiliaria.terrenos.application.dto.visual;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Solicitud de ejecución de una transición del pipeline (Kanban drag & drop).
 * En Fase 1 el único entityType soportado es TERRENO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Transición solicitada al PipelineEngine")
public class ExecutePipelineRequest {

    @NotBlank(message = "El tipo de entidad es obligatorio")
    @Schema(description = "Tipo de entidad", example = "TERRENO", requiredMode = Schema.RequiredMode.REQUIRED)
    private String entityType;

    @NotNull(message = "El id de la entidad es obligatorio")
    @Schema(description = "ID de la entidad", example = "42", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long entityId;

    @Schema(description = "Etapa origen declarada por el cliente (debe coincidir con la actual)", example = "DISPONIBLE")
    private String fromStage;

    @NotBlank(message = "La etapa destino es obligatoria")
    @Schema(description = "Etapa destino", example = "APARTADO", requiredMode = Schema.RequiredMode.REQUIRED)
    private String toStage;

    @Schema(description = "Clave del pipeline configurado", example = "default", defaultValue = "default")
    @Builder.Default
    private String configKey = "default";

    @Schema(description = "Contexto libre: datos de la entidad y parámetros para acciones/reglas "
            + "(ej. clienteNombre, montoApartado)")
    @Builder.Default
    private Map<String, Object> context = new LinkedHashMap<>();
}
