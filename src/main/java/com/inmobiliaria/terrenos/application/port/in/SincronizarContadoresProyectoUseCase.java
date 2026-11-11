package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.domain.entity.Proyecto;

/**
 * Puerto para sincronización de contadores de terrenos por proyecto (DIP / ISP).
 */
public interface SincronizarContadoresProyectoUseCase {

    void sincronizarContadores(Long proyectoId);

    void sincronizarContadores(Proyecto proyecto);
}
