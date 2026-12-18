package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import com.inmobiliaria.terrenos.infrastructure.notification.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Executor para acción NOTIFY (enviar notificaciones).
 *
 * @author Kevin
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotifyActionExecutor implements ActionExecutorRegistry.ActionExecutor {

    private final EmailService emailService;

    @Override
    public Object execute(
            PipelineVisualConfig.ActionConfig action,
            String entityType,
            Long entityId,
            PipelineExecuteUseCase.ExecutionContext context) {

        log.info("[NotifyExecutor] Enviando notificación: actionId={}, entityType={}, entityId={}",
                action.getId(), entityType, entityId);

        // Params esperados:
        // {
        //   "template": "apartado-confirmado",
        //   "to": "{{entity.clienteEmail}}",
        //   "subject": "Su apartado ha sido confirmado",
        //   "channels": ["EMAIL", "PUSH"],
        //   "data": { "customField": "value" }
        // }

        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) action.getParams();
        if (params == null) {
            throw new IllegalArgumentException("Params requeridos para acción NOTIFY");
        }

        String template = (String) params.get("template");
        String to = resolveTemplate((String) params.get("to"), entityType, entityId, context);
        String subject = resolveTemplate((String) params.get("subject"), entityType, entityId, context);
        String body = resolveTemplate((String) params.get("body"), entityType, entityId, context);

        if (to == null || to.isBlank()) {
            throw new IllegalArgumentException(
                    "Acción NOTIFY requiere params.to (destinatario); la transición no envía correo sin destinatario");
        }

        // Enviar email (métodos reales de EmailService)
        if (template != null) {
            emailService.sendTemplateEmail(to, subject, template, Map.of(
                    "entityType", entityType,
                    "entityId", entityId,
                    "to", to,
                    "subject", subject != null ? subject : "",
                    "body", body != null ? body : ""
            ));
        } else {
            emailService.sendSimpleEmail(to, subject, body);
        }

        return Map.of(
                "sent", true,
                "to", to,
                "subject", subject,
                "template", template
        );
    }

    private String resolveTemplate(String template, String entityType, Long entityId, PipelineExecuteUseCase.ExecutionContext context) {
        if (template == null) return null;
        // TODO: Implementar motor de templates (SpEL, Mustache, etc.)
        // Por ahora reemplazo simple
        return template
                .replace("{{entityType}}", entityType)
                .replace("{{entityId}}", entityId.toString())
                .replace("{{tenantId}}", context.tenantId().toString())
                .replace("{{userEmail}}", context.userEmail())
                .replace("{{correlationId}}", context.correlationId());
    }
}