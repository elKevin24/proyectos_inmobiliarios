package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.proyecto.ProyectoResponse;
import com.inmobiliaria.terrenos.domain.enums.EstadoProyecto;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Puerto de entrada para consultas de proyectos inmobiliarios (CQRS Query / ISP).
 */
public interface ConsultarProyectoUseCase {

    List<ProyectoResponse> listarProyectos();

    PagedResponse<ProyectoResponse> listarProyectosPaginado(
            EstadoProyecto estado,
            Boolean disponibles,
            Boolean activos,
            Pageable pageable);

    ProyectoResponse obtenerProyecto(Long id);

    List<ProyectoResponse> listarProyectosPorEstado(EstadoProyecto estado);

    List<ProyectoResponse> listarProyectosConTerrenosDisponibles();

    List<ProyectoResponse> listarProyectosActivos();
}
