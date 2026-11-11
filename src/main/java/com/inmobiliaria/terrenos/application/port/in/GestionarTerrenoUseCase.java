package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.terreno.CreateTerrenoRequest;
import com.inmobiliaria.terrenos.application.dto.terreno.TerrenoResponse;
import com.inmobiliaria.terrenos.application.dto.terreno.UpdateTerrenoRequest;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;

/**
 * Puerto de entrada para comandos de gestión de terrenos/lotes (CQRS Command / ISP).
 */
public interface GestionarTerrenoUseCase {

    TerrenoResponse crearTerreno(CreateTerrenoRequest request);

    TerrenoResponse actualizarTerreno(Long id, UpdateTerrenoRequest request);

    void eliminarTerreno(Long id);

    void eliminarTerreno(Long id, boolean force);

    TerrenoResponse cambiarEstado(Long id, EstadoTerreno nuevoEstado);
}
