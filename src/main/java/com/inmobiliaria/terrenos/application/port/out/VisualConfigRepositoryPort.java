package com.inmobiliaria.terrenos.application.port.out;

import com.inmobiliaria.terrenos.domain.entity.VisualConfig;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para repositorio de configuraciones visuales.
 *
 * @author Kevin
 * @version 1.0.0
 */
public interface VisualConfigRepositoryPort {

    Optional<VisualConfig> findActiveByTenantIdAndConfigTypeAndConfigKey(
            Long tenantId, String configType, String configKey);

    List<VisualConfig> findActiveByTenantIdAndConfigType(Long tenantId, String configType);

    List<VisualConfig> findByTenantIdOrderByTypeKeyVersion(Long tenantId);

    Optional<VisualConfig> findByIdAndTenantId(Long id, Long tenantId);

    VisualConfig save(VisualConfig config);

    void deactivatePreviousVersions(Long tenantId, String configType, String configKey);

    /** Versión máxima registrada para tenant+tipo+key (0 si no hay ninguna). */
    int findMaxVersion(Long tenantId, String configType, String configKey);

    boolean existsActiveByTenantIdAndConfigTypeAndConfigKey(
            Long tenantId, String configType, String configKey);

    void softDeleteByIdAndTenantId(Long id, Long tenantId);
}