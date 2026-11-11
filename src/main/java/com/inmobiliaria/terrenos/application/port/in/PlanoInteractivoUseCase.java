package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.plano.PlanoInteractivoResponse;

/**
 * Puerto de entrada para consulta de planos interactivos de proyectos (ISP).
 */
public interface PlanoInteractivoUseCase {

    PlanoInteractivoResponse obtenerPlanoInteractivo(Long proyectoId);
}
