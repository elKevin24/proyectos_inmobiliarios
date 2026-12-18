package com.inmobiliaria.terrenos.application.service.visual.dashboard;

import com.inmobiliaria.terrenos.domain.enums.EstadoApartado;
import com.inmobiliaria.terrenos.domain.repository.ApartadoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ApartadosResumenDataSourceProvider implements DashboardDataSourceProvider {

    private final ApartadoRepository apartadoRepository;

    @Override
    public String getDataSourceId() {
        return "apartados-resumen";
    }

    @Override
    public String getDisplayName() {
        return "Resumen de Apartados";
    }

    @Override
    public String getDescription() {
        return "Conteo de apartados activos, vigentes y vencidos del tenant";
    }

    @Override
    public String getCategory() {
        return "kpi";
    }

    @Override
    public Object resolve(Long tenantId, Map<String, Object> filters) {
        LocalDate hoy = LocalDate.now();
        long activos = apartadoRepository.countByTenantIdAndEstadoAndDeletedFalse(tenantId, EstadoApartado.ACTIVO);
        long vigentes = apartadoRepository.findApartadosVigentes(tenantId, hoy).size();
        long vencidos = apartadoRepository.findApartadosVencidos(tenantId, hoy).size();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("activos", activos);
        result.put("vigentes", vigentes);
        result.put("vencidos", vencidos);
        return result;
    }
}
