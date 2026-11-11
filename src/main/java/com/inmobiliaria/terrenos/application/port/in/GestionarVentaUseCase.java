package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.venta.CreateVentaRequest;
import com.inmobiliaria.terrenos.application.dto.venta.UpdateVentaRequest;
import com.inmobiliaria.terrenos.application.dto.venta.VentaResponse;
import com.inmobiliaria.terrenos.domain.enums.EstadoVenta;

/**
 * Puerto de entrada para comandos de gestión de ventas (CQRS Command / ISP).
 */
public interface GestionarVentaUseCase {

    VentaResponse crearVenta(CreateVentaRequest request);

    VentaResponse actualizarVenta(Long id, UpdateVentaRequest request);

    VentaResponse cambiarEstado(Long id, EstadoVenta nuevoEstado);

    VentaResponse cancelarVenta(Long id, String motivo);

    void eliminarVenta(Long id);
}
