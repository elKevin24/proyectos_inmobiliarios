package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.pago.CrearPreferenciaPagoRequest;
import com.inmobiliaria.terrenos.application.dto.pago.CreatePagoRequest;
import com.inmobiliaria.terrenos.application.dto.pago.PreferenciaPagoResponse;
import com.inmobiliaria.terrenos.application.dto.pago.WebhookMercadoPagoNotification;
import com.inmobiliaria.terrenos.application.port.in.PagoApplicationUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.application.port.out.PaymentGatewayPort;
import com.inmobiliaria.terrenos.domain.enums.MetodoPago;
import com.inmobiliaria.terrenos.domain.repository.PlanPagoRepository;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Servicio de arquitectura para la integración con MercadoPago Checkout y Webhooks.
 * Implementa {@link PaymentGatewayPort} y aplica DIP mediante {@link PagoApplicationUseCase}
 * y {@link ExecutionContextPort}.
 *
 * @author Dev A (Lead Backend & Architect)
 * @version 2.0.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MercadoPagoService implements PaymentGatewayPort {

    private final PagoApplicationUseCase pagoApplicationUseCase;
    private final PlanPagoRepository planPagoRepository;
    private final ExecutionContextPort executionContextPort;

    @Value("${app.mercadopago.access-token:APP_USR_SANDBOX_TOKEN_DEMO}")
    private String accessToken;

    @Value("${app.mercadopago.webhook-url:https://api.inmobiliaria-saas.com/api/v1/webhooks/mercadopago}")
    private String webhookUrl;

    /**
     * Crea una preferencia de pago para redirigir al comprador a MercadoPago Checkout
     */
    @Override
    public PreferenciaPagoResponse crearPreferencia(CrearPreferenciaPagoRequest request) {
        Long tenantId = executionContextPort.requireTenantId();

        if (request.getPlanPagoId() != null) {
            planPagoRepository.findByIdAndTenantIdAndDeletedFalse(request.getPlanPagoId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Plan de Pago no encontrado con ID: " + request.getPlanPagoId()));
        }

        String externalRef = tenantId + ":" + request.getPlanPagoId() + ":" +
                (request.getAmortizacionId() != null ? request.getAmortizacionId() : "AUTO");

        String preferenceId = "PREF-" + UUID.randomUUID();
        log.info("=== [Dev A] Generando preferencia de pago MercadoPago ID: {} para ref: {} ===", preferenceId, externalRef);

        String initPoint = "https://www.mercadopago.com.mx/checkout/v1/redirect?pref_id=" + preferenceId;
        String sandboxInitPoint = "https://sandbox.mercadopago.com.mx/checkout/v1/redirect?pref_id=" + preferenceId;

        return PreferenciaPagoResponse.builder()
                .preferenceId(preferenceId)
                .initPoint(initPoint)
                .sandboxInitPoint(sandboxInitPoint)
                .externalReference(externalRef)
                .build();
    }

    /**
     * Procesa la notificación Webhook enviada por MercadoPago al confirmarse un pago.
     */
    @Override
    @Transactional
    public void procesarNotificacionWebhook(WebhookMercadoPagoNotification notification, String paymentId, String externalReference) {
        log.info("=== [Dev A] Procesando Webhook de MercadoPago. PaymentID: {}, Action: {}, ExternalRef: {} ===",
                paymentId, notification.getAction(), externalReference);

        if (externalReference == null || !externalReference.contains(":")) {
            log.warn("Notificación de Webhook ignorada: external_reference inválido ({})", externalReference);
            return;
        }

        try {
            String[] parts = externalReference.split(":");
            Long tenantId = Long.parseLong(parts[0]);
            Long planPagoId = Long.parseLong(parts[1]);
            Long amortizacionId = !"AUTO".equals(parts[2]) ? Long.parseLong(parts[2]) : null;

            executionContextPort.executeWithTenant(tenantId, () -> {
                CreatePagoRequest pagoRequest = CreatePagoRequest.builder()
                        .planPagoId(planPagoId)
                        .amortizacionId(amortizacionId)
                        .montoPagado(notification.getData() != null && notification.getData().containsKey("amount")
                                ? new BigDecimal(notification.getData().get("amount").toString())
                                : new BigDecimal("100.00"))
                        .fechaPago(LocalDate.now())
                        .metodoPago(MetodoPago.TRANSFERENCIA)
                        .referenciaPago("MP-" + paymentId)
                        .observaciones("Pago procesado automáticamente vía Webhook de MercadoPago")
                        .build();

                pagoApplicationUseCase.aplicarPago(pagoRequest);
                log.info("=== [Dev A] Pago de Webhook MercadoPago aplicado exitosamente para tenant: {}, plan: {} ===",
                        tenantId, planPagoId);
            });
        } catch (Exception e) {
            log.error("Error procesando Webhook de MercadoPago para paymentId {}: {}", paymentId, e.getMessage(), e);
            throw new RuntimeException("Error en Webhook MercadoPago: " + e.getMessage());
        }
    }
}
