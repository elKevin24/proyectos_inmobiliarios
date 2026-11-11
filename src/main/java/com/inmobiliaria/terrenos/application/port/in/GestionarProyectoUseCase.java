package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.proyecto.CreateProyectoRequest;
import com.inmobiliaria.terrenos.application.dto.proyecto.ProyectoResponse;
import com.inmobiliaria.terrenos.application.dto.proyecto.UpdateProyectoRequest;
import com.inmobiliaria.terrenos.domain.enums.EstadoProyecto;

/**
 * Puerto de entrada para comandos de gestión de proyectos inmobiliarios (CQRS Command / ISP).
 */
public interface GestionarProyectoUseCase {

    ProyectoResponse crearProyecto(CreateProyectoRequest request);

    ProyectoResponse actualizarProyecto(Long id, UpdateProyectoRequest request);

    void eliminarProyecto(Long id);

    ProyectoResponse cambiarEstado(Long id, EstadoProyecto nuevoEstado);
}
