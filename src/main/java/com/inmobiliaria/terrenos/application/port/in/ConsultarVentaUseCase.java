package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.venta.VentaResponse;
import com.inmobiliaria.terrenos.domain.enums.EstadoVenta;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Puerto de entrada para consultas de ventas (CQRS Query / ISP).
 */
public interface ConsultarVentaUseCase {

    PagedResponse<VentaResponse> listarVentasPaginado(Pageable pageable);

    PagedResponse<VentaResponse> listarVentasPorEstadoPaginado(EstadoVenta estado, Pageable pageable);

    List<VentaResponse> listarVentas();

    List<VentaResponse> listarVentasPorEstado(EstadoVenta estado);

    VentaResponse obtenerVenta(Long id);
}
