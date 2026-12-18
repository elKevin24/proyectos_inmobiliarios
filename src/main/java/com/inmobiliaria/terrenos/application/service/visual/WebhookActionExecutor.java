package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Executor para acción WEBHOOK (llamar endpoint externo).
 *
 * @author Kevin
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WebhookActionExecutor implements ActionExecutorRegistry.ActionExecutor {

    private final RestTemplate restTemplate;

    @Override
    public Object execute(
            PipelineVisualConfig.ActionConfig action,
            String entityType,
            Long entityId,
            PipelineExecuteUseCase.ExecutionContext context) {

        log.info("[WebhookExecutor] Llamando webhook: actionId={}, entityType={}, entityId={}",
                action.getId(), entityType, entityId);

        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) action.getParams();
        if (params == null) {
            throw new IllegalArgumentException("Params requeridos para acción WEBHOOK");
        }

        String url = (String) params.get("url");
        String method = String.valueOf(params.getOrDefault("method", "POST")).toUpperCase();
        @SuppressWarnings("unchecked")
        Map<String, String> headers = (Map<String, String>) params.getOrDefault("headers", Map.of());
        Object body = params.get("body");
        // timeout: se respeta el del RestTemplate configurado (no se fuerza por acción en Fase 1)

        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("URL requerida para webhook");
        }

        // Preparar headers
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.setContentType(MediaType.APPLICATION_JSON);
        headers.forEach(httpHeaders::set);
        httpHeaders.set("X-Correlation-ID", context.correlationId());
        httpHeaders.set("X-Tenant-ID", context.tenantId().toString());
        httpHeaders.set("X-User-Email", context.userEmail());

        // Preparar body con template resolution
        Object resolvedBody = resolveBodyTemplate(body, entityType, entityId, context);

        HttpEntity<Object> request = new HttpEntity<>(resolvedBody, httpHeaders);

        // Ejecutar
        try {
            var response = restTemplate.exchange(url, org.springframework.http.HttpMethod.valueOf(method), request, Map.class);
            Map<String, Object> result = new java.util.LinkedHashMap<>();
            result.put("success", true);
            result.put("statusCode", response.getStatusCode().value());
            result.put("response", response.getBody());
            return result;
        } catch (Exception e) {
            log.error("[WebhookExecutor] Error llamando webhook: {}", e.getMessage());
            throw new RuntimeException("Webhook falló: " + e.getMessage(), e);
        }
    }

    private Object resolveBodyTemplate(Object body, String entityType, Long entityId, PipelineExecuteUseCase.ExecutionContext context) {
        if (body == null) return null;
        if (body instanceof String) {
            String str = (String) body;
            return str
                    .replace("{{entityType}}", entityType)
                    .replace("{{entityId}}", entityId.toString())
                    .replace("{{tenantId}}", context.tenantId().toString())
                    .replace("{{userEmail}}", context.userEmail())
                    .replace("{{correlationId}}", context.correlationId());
        }
        return body; // Si es objeto, devolver tal cual
    }
}