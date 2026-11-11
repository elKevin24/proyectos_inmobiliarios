package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.apartado.ApartadoResponse;
import com.inmobiliaria.terrenos.application.dto.apartado.CreateApartadoRequest;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Puerto de entrada para operaciones de apartados (ISP).
 */
public interface ApartadoUseCase {

    PagedResponse<ApartadoResponse> listarApartadosPaginado(Pageable pageable);

    List<ApartadoResponse> listarApartados();

    List<ApartadoResponse> listarApartadosVigentes();

    List<ApartadoResponse> listarApartadosVencidos();

    ApartadoResponse obtenerApartado(Long id);

    ApartadoResponse crearApartado(CreateApartadoRequest request);

    ApartadoResponse cancelarApartado(Long id, String motivo);

    void eliminarApartado(Long id);
}
