package com.inmobiliaria.terrenos.application.port.in;

/**
 * Puerto de entrada segregado para el archivado de logs históricos de auditoría (ISP & DIP).
 */
public interface ArchivarAuditoriaUseCase {

    int archivarLogsAntiguos();
}
