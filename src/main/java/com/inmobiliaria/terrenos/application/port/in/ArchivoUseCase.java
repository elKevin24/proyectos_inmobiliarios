package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.archivo.ArchivoResponse;
import com.inmobiliaria.terrenos.domain.enums.TipoArchivo;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Puerto de entrada para gestión de archivos y multimedia (ISP).
 */
public interface ArchivoUseCase {

    ArchivoResponse subirArchivo(MultipartFile file, TipoArchivo tipo, Long proyectoId, Long terrenoId, String descripcion);

    Resource descargarArchivo(Long id);

    ArchivoResponse obtenerArchivo(Long id);

    List<ArchivoResponse> listarArchivos(Long proyectoId, Long terrenoId, TipoArchivo tipo);

    List<ArchivoResponse> obtenerGaleria(Long proyectoId);

    List<ArchivoResponse> obtenerVersiones(Long proyectoId, String nombreOriginal);

    void eliminarArchivo(Long id);
}
