package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.venta.VentaResponse;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Componente dedicado al enriquecimiento de DTOs de venta con datos descriptivos de lote y proyecto (SRP).
 */
@Component
@RequiredArgsConstructor
public class VentaResponseEnricher {

    private final TerrenoRepository terrenoRepository;
    private final ProyectoRepository proyectoRepository;

    public VentaResponse enriquecer(VentaResponse response) {
        if (response == null) {
            return null;
        }
        if (response.getTerrenoId() != null &&
                (response.getTerrenoNumeroLote() == null || response.getProyectoId() == null)
                && terrenoRepository != null) {
            terrenoRepository.findById(response.getTerrenoId()).ifPresent(terreno -> {
                if (response.getTerrenoNumeroLote() == null) {
                    response.setTerrenoNumeroLote(terreno.getNumeroLote());
                }
                if (response.getTerrenoManzana() == null) {
                    response.setTerrenoManzana(terreno.getManzana());
                }
                if (response.getProyectoId() == null) {
                    response.setProyectoId(terreno.getProyectoId());
                }
                if (response.getProyectoNombre() == null && terreno.getProyecto() != null) {
                    response.setProyectoNombre(terreno.getProyecto().getNombre());
                }
            });
        }
        if (response.getProyectoId() != null && response.getProyectoNombre() == null && proyectoRepository != null) {
            proyectoRepository.findById(response.getProyectoId())
                    .ifPresent(proyecto -> response.setProyectoNombre(proyecto.getNombre()));
        }
        return response;
    }

    public List<VentaResponse> enriquecerLista(List<VentaResponse> responses) {
        if (responses != null) {
            responses.forEach(this::enriquecer);
        }
        return responses;
    }
}
