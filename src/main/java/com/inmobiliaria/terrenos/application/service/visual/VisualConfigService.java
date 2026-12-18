package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.VisualConfigDto;
import com.inmobiliaria.terrenos.application.mapper.VisualConfigMapper;
import com.inmobiliaria.terrenos.application.port.in.VisualConfigUseCase;
import com.inmobiliaria.terrenos.application.port.out.VisualConfigRepositoryPort;
import com.inmobiliaria.terrenos.domain.entity.VisualConfig;
import com.inmobiliaria.terrenos.infrastructure.config.VisualConfigValidator;
import com.inmobiliaria.terrenos.infrastructure.context.SpringExecutionContextAdapter;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;
import com.inmobiliaria.terrenos.shared.exception.BusinessException;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Servicio de configuraciones visuales.
 *
 * @author Kevin
 * @version 1.0.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VisualConfigService implements VisualConfigUseCase {

    private final VisualConfigRepositoryPort repositoryPort;
    private final VisualConfigMapper mapper;
    private final SpringExecutionContextAdapter executionContext;
    private final VisualConfigValidator validator;

    @Override
    @Transactional(readOnly = true)
    public VisualConfigDto getActiveConfig(String configType, String configKey) {
        Long tenantId = executionContext.requireTenantId();
        String normalizedType = configType != null ? configType.toUpperCase() : null;
        log.debug("Obteniendo config activa: tenant={}, type={}, key={}", tenantId, normalizedType, configKey);

        return repositoryPort.findActiveByTenantIdAndConfigTypeAndConfigKey(tenantId, normalizedType, configKey)
                .map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Configuración no encontrada: " + normalizedType + "/" + configKey));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VisualConfigDto> getActiveConfigsByType(String configType) {
        Long tenantId = executionContext.requireTenantId();
        log.debug("Obteniendo configs activas por tipo: tenant={}, type={}", tenantId, configType);

        return repositoryPort.findActiveByTenantIdAndConfigType(tenantId, configType).stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<VisualConfigDto> getAllConfigsByTenant() {
        Long tenantId = executionContext.requireTenantId();
        log.debug("Obteniendo todas las configs: tenant={}", tenantId);

        return repositoryPort.findByTenantIdOrderByTypeKeyVersion(tenantId).stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<VisualConfigDto> getConfigsByTenant(int page, int size, String configType) {
        Long tenantId = executionContext.requireTenantId();
        Pageable pageable = PageRequest.of(page, size, Sort.by("configType", "configKey", "version").descending());

        // TODO: Implementar query con filtro por configType en repository
        // Por ahora traemos todas y filtramos en memoria (mejorar con query custom)
        List<VisualConfigDto> all = getAllConfigsByTenant();
        if (configType != null && !configType.isBlank()) {
            all = all.stream().filter(c -> configType.equalsIgnoreCase(c.getConfigType())).collect(Collectors.toList());
        }

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), all.size());
        List<VisualConfigDto> content = start < end ? all.subList(start, end) : List.of();

        long total = all.size();
        int totalPages = size > 0 ? (int) Math.ceil((double) total / size) : 0;
        return PagedResponse.<VisualConfigDto>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(total)
                .totalPages(totalPages)
                .first(page == 0)
                .last(totalPages == 0 || page >= totalPages - 1)
                .empty(content.isEmpty())
                .build();
    }

    @Override
    @Transactional
    public VisualConfigDto upsertConfig(VisualConfigDto configDto) {
        if (configDto.getConfigType() != null) {
            configDto.setConfigType(configDto.getConfigType().toUpperCase());
        }
        Long tenantId = executionContext.requireTenantId();
        String userEmail = executionContext.currentUsernameOrDefault("system");

        log.info("Guardando config: tenant={}, type={}, key={}", tenantId, configDto.getConfigType(), configDto.getConfigKey());

        // Validar config contra schema
        ValidationResult validation = validator.validate(configDto.getConfigType(), configDto.getConfigJson());
        if (!validation.valid()) {
            throw new BusinessException("Configuración inválida: " + String.join(", ", validation.errors()));
        }

        // Desactivar versión anterior
        repositoryPort.deactivatePreviousVersions(tenantId, configDto.getConfigType(), configDto.getConfigKey());

        // Crear nueva versión
        VisualConfig entity = mapper.toEntity(configDto);
        entity.setTenantId(tenantId);
        entity.setCreatedBy(userEmail);
        entity.setVersion(repositoryPort.findMaxVersion(
                tenantId, configDto.getConfigType(), configDto.getConfigKey()) + 1);
        entity.setIsActive(true);

        VisualConfig saved = repositoryPort.save(entity);
        log.info("Config guardada: id={}, version={}", saved.getId(), saved.getVersion());

        return mapper.toDto(saved);
    }

    @Override
    @Transactional
    public void deleteConfig(Long configId) {
        Long tenantId = executionContext.requireTenantId();
        log.info("Eliminando config: tenant={}, id={}", tenantId, configId);

        if (!repositoryPort.findByIdAndTenantId(configId, tenantId).isPresent()) {
            throw new ResourceNotFoundException("Configuración no encontrada con id: " + configId);
        }

        repositoryPort.softDeleteByIdAndTenantId(configId, tenantId);
    }

    @Override
    @Transactional(readOnly = true)
    public ValidationResult validateConfig(String configType, Object configJson) {
        return validator.validate(configType, configJson);
    }
}