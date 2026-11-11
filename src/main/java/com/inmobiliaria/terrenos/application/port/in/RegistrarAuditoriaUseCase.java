package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.domain.enums.TipoAccionAudit;
import com.inmobiliaria.terrenos.domain.enums.TipoOperacionAudit;

import java.util.Map;

/**
 * Puerto de entrada segregado para el registro de eventos de auditoría (ISP & DIP).
 */
public interface RegistrarAuditoriaUseCase {

    void registrarAccionSimple(TipoAccionAudit tipoAccion, String descripcion, Map<String, Object> metadata);

    void registrarLogin(String usuarioEmail, Long usuarioId);

    void registrarLoginFallido(String usuarioEmail, String motivo);

    void registrarLogout();

    void registrarCambioCritico(String tabla, Long registroId, String campo,
                                String valorAnterior, String valorNuevo,
                                TipoOperacionAudit operacion, String motivo);

    void registrarCambiosMultiples(String tabla, Long registroId,
                                   Map<String, String[]> cambios,
                                   TipoOperacionAudit operacion, String motivo);
}
