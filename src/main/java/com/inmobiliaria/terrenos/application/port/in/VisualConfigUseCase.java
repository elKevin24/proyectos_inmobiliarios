package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.visual.VisualConfigDto;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;

import java.util.List;

/**
 * Casos de uso para gestión de configuraciones visuales.
 *
 * @author Kevin
 * @version 1.0.0
 */
public interface VisualConfigUseCase {

    /**
     * Obtiene la configuración activa por tenant, tipo y key.
     */
    VisualConfigDto getActiveConfig(String configType, String configKey);

    /**
     * Obtiene todas las configuraciones activas por tenant y tipo.
     */
    List<VisualConfigDto> getActiveConfigsByType(String configType);

    /**
     * Obtiene todas las configuraciones por tenant (incluye historial de versiones).
     */
    List<VisualConfigDto> getAllConfigsByTenant();

    /**
     * Obtiene configuraciones por tenant con paginación.
     */
    PagedResponse<VisualConfigDto> getConfigsByTenant(int page, int size, String configType);

    /**
     * Crea o actualiza una configuración (upsert con versionado).
     * Desactiva la versión anterior y crea una nueva.
     */
    VisualConfigDto upsertConfig(VisualConfigDto configDto);

    /**
     * Elimina lógicamente una configuración.
     */
    void deleteConfig(Long configId);

    /**
     * Valida una configuración contra su schema (Zod/JSON Schema).
     */
    ValidationResult validateConfig(String configType, Object configJson);

    /**
     * Resultado de validación.
     */
    record ValidationResult(
            boolean valid,
            List<String> errors,
            List<String> warnings
    ) {}
}