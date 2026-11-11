package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.terreno.TerrenoResponse;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Puerto de entrada para consultas de terrenos/lotes (CQRS Query / ISP).
 */
public interface ConsultarTerrenoUseCase {

    PagedResponse<TerrenoResponse> listarTerrenosPaginado(Pageable pageable);

    PagedResponse<TerrenoResponse> listarTerrenosPorProyectoPaginado(Long proyectoId, Pageable pageable);

    PagedResponse<TerrenoResponse> listarTerrenosPorEstadoPaginado(EstadoTerreno estado, Pageable pageable);

    List<TerrenoResponse> listarTerrenos();

    List<TerrenoResponse> listarTerrenosPorProyecto(Long proyectoId);

    List<TerrenoResponse> listarTerrenosPorEstado(EstadoTerreno estado);

    List<TerrenoResponse> listarTerrenosDisponibles(Long proyectoId);

    TerrenoResponse obtenerTerreno(Long id);
}
