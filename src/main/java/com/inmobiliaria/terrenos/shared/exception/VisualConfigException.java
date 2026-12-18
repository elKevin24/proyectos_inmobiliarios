package com.inmobiliaria.terrenos.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Excepción de negocio para configuraciones visuales (Fase 0/1 Visual-First).
 * El manejo HTTP lo realiza GlobalExceptionHandler a partir del status.
 */
public class VisualConfigException extends BusinessException {

    public VisualConfigException(String message, HttpStatus status) {
        super(message, "VISUAL_CONFIG_ERROR", status);
    }

    public static VisualConfigException noEncontrada(String type, String key) {
        return new VisualConfigException(
                "Configuración visual no encontrada: " + type + "/" + key, HttpStatus.NOT_FOUND);
    }

    public static VisualConfigException noEncontradaPorId(Long id) {
        return new VisualConfigException(
                "Configuración visual no encontrada con id: " + id, HttpStatus.NOT_FOUND);
    }

    public static VisualConfigException invalida(String message) {
        return new VisualConfigException(message, HttpStatus.BAD_REQUEST);
    }

    public static VisualConfigException argumentoInvalido(String message) {
        return new VisualConfigException(message, HttpStatus.BAD_REQUEST);
    }
}
