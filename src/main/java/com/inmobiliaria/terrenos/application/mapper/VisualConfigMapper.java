package com.inmobiliaria.terrenos.application.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.application.dto.visual.VisualConfigDto;
import com.inmobiliaria.terrenos.domain.entity.VisualConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Mapper entidad ↔ DTO de VisualConfig. Manual (no MapStruct) porque
 * la entidad guarda el JSON como String y el DTO lo expone como Object:
 * se serializa/parsea con Jackson en ambos sentidos.
 * El contrato público (toDto/toEntity) no cambia para los consumidores.
 */
@Component
public class VisualConfigMapper {

    @Autowired
    private ObjectMapper objectMapper;

    public VisualConfigDto toDto(VisualConfig entity) {
        if (entity == null) {
            return null;
        }
        Object parsed = null;
        if (entity.getConfigJson() != null) {
            try {
                parsed = objectMapper.readValue(entity.getConfigJson(), Object.class);
            } catch (JsonProcessingException e) {
                parsed = entity.getConfigJson();
            }
        }
        return VisualConfigDto.builder()
                .id(entity.getId())
                .tenantId(entity.getTenantId())
                .configType(entity.getConfigType())
                .configKey(entity.getConfigKey())
                .configJson(parsed)
                .version(entity.getVersion())
                .isActive(entity.getIsActive())
                .description(entity.getDescription())
                .createdBy(entity.getCreatedBy())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public VisualConfig toEntity(VisualConfigDto dto) {
        if (dto == null) {
            return null;
        }
        String json = null;
        if (dto.getConfigJson() != null) {
            json = dto.getConfigJson() instanceof String str
                    ? str
                    : writeJson(dto.getConfigJson());
        }
        VisualConfig entity = VisualConfig.builder()
                .configType(dto.getConfigType())
                .configKey(dto.getConfigKey())
                .configJson(json)
                .version(dto.getVersion())
                .isActive(dto.getIsActive())
                .description(dto.getDescription())
                .createdBy(dto.getCreatedBy())
                .build();
        entity.setId(dto.getId());
        entity.setTenantId(dto.getTenantId());
        return entity;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("configJson no serializable a JSON: " + e.getMessage(), e);
        }
    }
}
