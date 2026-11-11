package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.pago.CreatePlanPagoRequest;
import com.inmobiliaria.terrenos.application.dto.pago.PlanPagoResponse;
import com.inmobiliaria.terrenos.application.dto.pago.UpdatePlanPagoRequest;

import java.util.List;

/**
 * Puerto de entrada segregado para la gestión del ciclo de vida de planes de pago (ISP & DIP).
 */
public interface PlanPagoUseCase {
    PlanPagoResponse crearPlanPago(CreatePlanPagoRequest request);
    PlanPagoResponse obtenerPlanPago(Long id);
    List<PlanPagoResponse> listarPlanesPago();
    void eliminarPlanPago(Long id);
    PlanPagoResponse obtenerPlanPagoPorVenta(Long ventaId);
    PlanPagoResponse actualizarPlanPago(Long id, UpdatePlanPagoRequest request);
}
