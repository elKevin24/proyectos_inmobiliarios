package com.inmobiliaria.terrenos.infrastructure.persistence;

import com.inmobiliaria.terrenos.application.port.out.VisualConfigRepositoryPort;
import com.inmobiliaria.terrenos.domain.entity.VisualConfig;
import com.inmobiliaria.terrenos.domain.repository.VisualConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Adaptador del puerto de salida de configuraciones visuales.
 * Delega en el repositorio Spring Data (mismo patrón que el resto
 * de adaptadores de infraestructura del proyecto).
 */
@Component
@RequiredArgsConstructor
public class VisualConfigRepositoryAdapter implements VisualConfigRepositoryPort {

    private final VisualConfigRepository repository;

    @Override
    public Optional<VisualConfig> findActiveByTenantIdAndConfigTypeAndConfigKey(
            Long tenantId, String configType, String configKey) {
        return repository.findActiveByTenantIdAndConfigTypeAndConfigKey(tenantId, configType, configKey);
    }

    @Override
    public List<VisualConfig> findActiveByTenantIdAndConfigType(Long tenantId, String configType) {
        return repository.findActiveByTenantIdAndConfigType(tenantId, configType);
    }

    @Override
    public List<VisualConfig> findByTenantIdOrderByTypeKeyVersion(Long tenantId) {
        return repository.findByTenantIdOrderByTypeKeyVersion(tenantId);
    }

    @Override
    public Optional<VisualConfig> findByIdAndTenantId(Long id, Long tenantId) {
        return repository.findById(id)
                .filter(config -> tenantId.equals(config.getTenantId()));
    }

    @Override
    public VisualConfig save(VisualConfig config) {
        return repository.save(config);
    }

    @Override
    @Transactional
    public void deactivatePreviousVersions(Long tenantId, String configType, String configKey) {
        repository.deactivatePreviousVersions(tenantId, configType, configKey);
    }

    @Override
    public int findMaxVersion(Long tenantId, String configType, String configKey) {
        Integer max = repository.findMaxVersion(tenantId, configType, configKey);
        return max == null ? 0 : max;
    }

    @Override
    @Transactional
    public void softDeleteByIdAndTenantId(Long id, Long tenantId) {
        repository.softDeleteByIdAndTenantId(id, tenantId);
    }

    @Override
    public boolean existsActiveByTenantIdAndConfigTypeAndConfigKey(
            Long tenantId, String configType, String configKey) {
        return repository.existsActiveByTenantIdAndConfigTypeAndConfigKey(tenantId, configType, configKey);
    }
}
