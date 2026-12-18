package com.inmobiliaria.terrenos.application.service.visual.dashboard;

import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class TerrenosEstadoDataSourceProvider implements DashboardDataSourceProvider {

    private final TerrenoRepository terrenoRepository;

    @Override
    public String getDataSourceId() {
        return "terrenos-estado";
    }

    @Override
    public String getDisplayName() {
        return "Terrenos por Estado";
    }

    @Override
    public String getDescription() {
        return "Distribución de lotes/terrenos por estado (DISPONIBLE, APARTADO, VENDIDO, RESERVADO)";
    }

    @Override
    public String getCategory() {
        return "chart";
    }

    @Override
    public Object resolve(Long tenantId, Map<String, Object> filters) {
        List<Terreno> terrenos = terrenoRepository.findByTenantIdAndDeletedFalse(tenantId);

        long disponibles = terrenos.stream().filter(t -> t.getEstado() == EstadoTerreno.DISPONIBLE).count();
        long apartados = terrenos.stream().filter(t -> t.getEstado() == EstadoTerreno.APARTADO).count();
        long vendidos = terrenos.stream().filter(t -> t.getEstado() == EstadoTerreno.VENDIDO).count();
        long reservados = terrenos.stream().filter(t -> t.getEstado() == EstadoTerreno.RESERVADO).count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalTerrenos", terrenos.size());
        result.put("disponibles", disponibles);
        result.put("apartados", apartados);
        result.put("vendidos", vendidos);
        result.put("reservados", reservados);
        result.put("series", List.of(
                Map.of("name", "DISPONIBLE", "value", disponibles, "color", "#4CAF50"),
                Map.of("name", "APARTADO", "value", apartados, "color", "#FFC107"),
                Map.of("name", "VENDIDO", "value", vendidos, "color", "#F44336"),
                Map.of("name", "RESERVADO", "value", reservados, "color", "#2196F3")
        ));
        return result;
    }
}
