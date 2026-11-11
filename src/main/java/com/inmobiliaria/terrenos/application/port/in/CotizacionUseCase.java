package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.cotizacion.CotizacionResponse;
import com.inmobiliaria.terrenos.application.dto.cotizacion.CreateCotizacionRequest;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Puerto de entrada para gestión de cotizaciones (ISP).
 */
public interface CotizacionUseCase {

    PagedResponse<CotizacionResponse> listarCotizacionesPaginado(Pageable pageable);

    List<CotizacionResponse> listarCotizaciones();

    List<CotizacionResponse> listarCotizacionesVigentes();

    List<CotizacionResponse> buscarPorCliente(String nombreCliente);

    CotizacionResponse obtenerCotizacion(Long id);

    CotizacionResponse crearCotizacion(CreateCotizacionRequest request);

    void eliminarCotizacion(Long id);
}
