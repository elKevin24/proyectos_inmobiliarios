package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Executor para acción UPDATE_FIELD (actualizar campo de entidad).
 *
 * @author Kevin
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UpdateFieldActionExecutor implements ActionExecutorRegistry.ActionExecutor {

    private final TerrenoRepository terrenoRepository;

    @Override
    public Object execute(
            PipelineVisualConfig.ActionConfig action,
            String entityType,
            Long entityId,
            PipelineExecuteUseCase.ExecutionContext context) {

        log.info("[UpdateFieldExecutor] Actualizando campo: actionId={}, entityType={}, entityId={}",
                action.getId(), entityType, entityId);

        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) action.getParams();
        if (params == null) {
            throw new IllegalArgumentException("Params requeridos para acción UPDATE_FIELD");
        }

        String field = (String) params.get("field");
        Object value = params.get("value");

        if (field == null || field.isBlank()) {
            throw new IllegalArgumentException("Field requerido para acción UPDATE_FIELD");
        }

        // Resolver value si es template
        Object resolvedValue = resolveValueTemplate(value, entityType, entityId, context);

        // Ejecutar según tipo de entidad
        switch (entityType.toUpperCase()) {
            case "TERRENO":
                return updateTerrenoField(entityId, field, resolvedValue, context);
            case "VENTA":
                // return updateVentaField(entityId, field, resolvedValue);
            case "APARTADO":
                // return updateApartadoField(entityId, field, resolvedValue);
            case "COTIZACION":
                // return updateCotizacionField(entityId, field, resolvedValue);
            default:
                throw new IllegalArgumentException("Tipo de entidad no soportado: " + entityType);
        }
    }

    private Object updateTerrenoField(Long terrenoId, String field, Object value, PipelineExecuteUseCase.ExecutionContext context) {
        Terreno terreno = terrenoRepository
                .findByIdAndTenantIdAndDeletedFalse(terrenoId, context.tenantId())
                .orElseThrow(() -> new ResourceNotFoundException("Terreno no encontrado con id: " + terrenoId));

        switch (field.toLowerCase()) {
            case "estado":
                terreno.cambiarEstadoValidado(com.inmobiliaria.terrenos.domain.enums.EstadoTerreno.valueOf(value.toString().toUpperCase()));
                break;
            case "preciobase":
                terreno.setPrecioBase(new java.math.BigDecimal(value.toString()));
                terreno.calcularPrecioFinal();
                break;
            case "precioajuste":
                terreno.setPrecioAjuste(new java.math.BigDecimal(value.toString()));
                terreno.calcularPrecioFinal();
                break;
            case "preciomultiplicador":
                terreno.setPrecioMultiplicador(new java.math.BigDecimal(value.toString()));
                terreno.calcularPrecioFinal();
                break;
            case "observaciones":
                terreno.setObservaciones(value.toString());
                break;
            default:
                throw new IllegalArgumentException("Campo no soportado para Terreno: " + field);
        }

        terrenoRepository.save(terreno);
        return Map.of("updated", true, "field", field, "newValue", value);
    }

    private Object resolveValueTemplate(Object value, String entityType, Long entityId, PipelineExecuteUseCase.ExecutionContext context) {
        if (value instanceof String) {
            String str = (String) value;
            return str
                    .replace("{{entityType}}", entityType)
                    .replace("{{entityId}}", entityId.toString())
                    .replace("{{tenantId}}", context.tenantId().toString())
                    .replace("{{userEmail}}", context.userEmail())
                    .replace("{{correlationId}}", context.correlationId());
        }
        return value;
    }
}