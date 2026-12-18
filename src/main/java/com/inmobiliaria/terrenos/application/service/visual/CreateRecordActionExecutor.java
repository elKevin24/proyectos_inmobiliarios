package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.apartado.ApartadoResponse;
import com.inmobiliaria.terrenos.application.dto.apartado.CreateApartadoRequest;
import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.ApartadoUseCase;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Executor para acción CREATE_RECORD (Fase 1): único recordType real
 * soportado = APARTADO. Construye el CreateApartadoRequest desde
 * params.data fusionado con el contexto libre de la ejecución
 * (context.data, ej. lo que captura el modal del Kanban) y delega en
 * ApartadoUseCase, que crea el apartado y pasa el terreno a APARTADO.
 * Otros recordType fallan explícitamente (no se simula éxito).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CreateRecordActionExecutor implements ActionExecutorRegistry.ActionExecutor {

    private static final BigDecimal DEFAULT_MONTO_PORCENTAJE = new BigDecimal("0.10");

    private final ApartadoUseCase apartadoUseCase;
    private final TerrenoRepository terrenoRepository;

    @Override
    public Object execute(
            PipelineVisualConfig.ActionConfig action,
            String entityType,
            Long entityId,
            PipelineExecuteUseCase.ExecutionContext context) {

        log.info("[CreateRecordExecutor] Creando registro: actionId={}, entityType={}, entityId={}",
                action.getId(), entityType, entityId);

        Map<String, Object> params = asMap(action.getParams());
        String recordType = params.getOrDefault("recordType", "APARTADO").toString().toUpperCase();
        if (!"APARTADO".equals(recordType)) {
            throw new IllegalArgumentException(
                    "CREATE_RECORD solo soporta recordType=APARTADO en Fase 1, no '" + recordType + "'");
        }
        if (!"TERRENO".equalsIgnoreCase(entityType)) {
            throw new IllegalArgumentException(
                    "CREATE_RECORD APARTADO requiere entityType=TERRENO, no " + entityType);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        if (context.data() != null) {
            data.putAll(context.data());
        }
        data.putAll(asMap(params.get("data"))); // lo configurado en el builder manda sobre el contexto

        CreateApartadoRequest request = new CreateApartadoRequest();
        request.setTerrenoId(entityId);
        request.setClienteId(asLong(data.get("clienteId")));
        request.setClienteNombre(asString(data.get("clienteNombre")));
        request.setClienteEmail(asString(data.get("clienteEmail")));
        request.setClienteTelefono(asString(data.get("clienteTelefono")));
        request.setClienteDireccion(asString(data.get("clienteDireccion")));
        request.setPrecioTotal(asDecimal(data.get("precioTotal")));
        request.setMontoApartado(resolveMonto(data, params, entityId));
        request.setDuracionDias(asInteger(data.get("duracionDias")));
        String observaciones = asString(data.get("observaciones"));
        request.setObservaciones(observaciones != null ? observaciones
                : "Creado desde Pipeline Kanban");

        ApartadoResponse created = apartadoUseCase.crearApartado(request);
        log.info("[CreateRecordExecutor] Apartado creado id={} terreno={}",
                created != null ? created.getId() : null, entityId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("created", true);
        result.put("recordType", "APARTADO");
        result.put("apartadoId", created != null ? created.getId() : null);
        result.put("entityRef", entityType + ":" + entityId);
        return result;
    }

    private BigDecimal resolveMonto(Map<String, Object> data, Map<String, Object> params, Long terrenoId) {
        BigDecimal monto = asDecimal(data.get("montoApartado"));
        if (monto != null) {
            return monto;
        }
        BigDecimal porcentaje = asDecimal(params.get("montoPorcentaje"));
        if (porcentaje == null) {
            porcentaje = DEFAULT_MONTO_PORCENTAJE;
        }
        final BigDecimal porcentajeFinal = porcentaje;
        return terrenoRepository.findById(terrenoId)
                .map(this::precio)
                .map(precio -> precio.multiply(porcentajeFinal))
                .orElse(null);
    }

    private BigDecimal precio(Terreno terreno) {
        if (terreno.getPrecioFinal() != null) {
            return terreno.getPrecioFinal();
        }
        return terreno.getPrecioBase() != null ? terreno.getPrecioBase() : BigDecimal.ZERO;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return value instanceof Map ? (Map<String, Object>) value : Map.of();
    }

    private String asString(Object value) {
        return value != null && !String.valueOf(value).isBlank() ? String.valueOf(value) : null;
    }

    private Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String str) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Integer asInteger(Object value) {
        Long asLong = asLong(value);
        return asLong != null ? asLong.intValue() : null;
    }

    private BigDecimal asDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof String str) {
            try {
                return new BigDecimal(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
