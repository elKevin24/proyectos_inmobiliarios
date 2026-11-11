package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.pago.EstadoCuentaResponse;
import com.inmobiliaria.terrenos.application.dto.pago.TablaAmortizacionResponse;

/**
 * Puerto de entrada segregado para consultas financieras de estado de cuenta
 * y tabla de amortización (ISP & DIP).
 */
public interface EstadoCuentaUseCase {

    TablaAmortizacionResponse obtenerTablaAmortizacion(Long planPagoId);

    EstadoCuentaResponse obtenerEstadoCuenta(Long planPagoId);
}
