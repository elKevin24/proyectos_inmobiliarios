package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.plano.ConfirmarIngestaRequest;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Puerto de entrada para análisis e ingesta de planos mediante CV/OCR (ISP).
 */
public interface PlanoIngestaUseCase {

    String iniciarAnalisisPorNombre(Long proyectoId, String nombreAlmacenado);

    String iniciarAnalisis(Long proyectoId, MultipartFile file) throws IOException;

    void confirmarIngesta(ConfirmarIngestaRequest request);
}
