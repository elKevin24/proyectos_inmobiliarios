package com.inmobiliaria.terrenos.application.dto.visual;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO base para configuraciones visuales.
 *
 * @author Kevin
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Configuración visual genérica")
public class VisualConfigDto {

    @Schema(description = "ID de la configuración", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotNull(message = "El tipo de configuración es obligatorio")
    @Schema(description = "Tipo de configuración visual", example = "PIPELINE", allowableValues = {"PIPELINE", "PLANO", "DASHBOARD", "FORM", "WORKFLOW"})
    private String configType;

    @NotBlank(message = "La clave de configuración es obligatoria")
    @Size(max = 100, message = "La clave no puede exceder 100 caracteres")
    @Schema(description = "Clave única de la configuración", example = "ventas-default")
    private String configKey;

    @NotNull(message = "La configuración JSON es obligatoria")
    @Schema(description = "Configuración completa en JSON", implementation = Object.class)
    private Object configJson;

    @Schema(description = "Versión de la configuración", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer version;

    @Schema(description = "Si la configuración está activa", example = "true", accessMode = Schema.AccessMode.READ_ONLY)
    private Boolean isActive;

    @Size(max = 500, message = "La descripción no puede exceder 500 caracteres")
    @Schema(description = "Descripción opcional", example = "Pipeline principal de ventas")
    private String description;

    @Schema(description = "Usuario que creó la configuración", example = "admin@empresa.com", accessMode = Schema.AccessMode.READ_ONLY)
    private String createdBy;

    @Schema(description = "Fecha de creación", example = "2026-01-15T10:30:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime createdAt;

    @Schema(description = "Fecha de última actualización", example = "2026-01-15T10:30:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime updatedAt;

    @JsonProperty("tenantId")
    @Schema(description = "ID del tenant (se establece automáticamente)", accessMode = Schema.AccessMode.READ_ONLY)
    private Long tenantId;
}