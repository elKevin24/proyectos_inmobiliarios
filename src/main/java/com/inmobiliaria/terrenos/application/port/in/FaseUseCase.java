package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.fase.CreateFaseRequest;
import com.inmobiliaria.terrenos.application.dto.fase.FaseResponse;
import com.inmobiliaria.terrenos.application.dto.fase.UpdateFaseRequest;

import java.util.List;

/**
 * Puerto de entrada para gestión de fases de proyecto (ISP).
 */
public interface FaseUseCase {

    List<FaseResponse> listarFases();

    List<FaseResponse> listarFasesPorProyecto(Long proyectoId);

    List<FaseResponse> listarFasesActivas(Long proyectoId);

    FaseResponse obtenerFase(Long id);

    FaseResponse crearFase(CreateFaseRequest request);

    FaseResponse actualizarFase(Long id, UpdateFaseRequest request);

    void eliminarFase(Long id);

    void actualizarContadoresFase(Long faseId);
}
