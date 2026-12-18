package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;

import java.util.List;
import java.util.Map;

/**
 * Plantilla del pipeline comercial por defecto (Fase 1).
 * Los ids de etapa son nombres de EstadoTerreno para que el Kanban
 * mapee directo a terreno.estado. La transición a APARTADO crea el
 * apartado real (CREATE_RECORD) y notifica sin bloquear si no hay
 * destinatario configurado.
 */
public final class PipelineDefaultTemplate {

    public static final String DEFAULT_TYPE = "PIPELINE";
    public static final String DEFAULT_KEY = "default";

    private PipelineDefaultTemplate() {
    }

    public static PipelineVisualConfig defaultPipeline() {
        PipelineVisualConfig.ActionConfig createApartado = PipelineVisualConfig.ActionConfig.builder()
                .id("crear-apartado")
                .type("CREATE_RECORD")
                .name("Crear apartado real")
                .order(1)
                .blocking(true)
                .params(Map.of("recordType", "APARTADO"))
                .build();
        PipelineVisualConfig.ActionConfig notify = PipelineVisualConfig.ActionConfig.builder()
                .id("notificar-cambio")
                .type("NOTIFY")
                .name("Notificar cambio de etapa")
                .order(2)
                .blocking(false)
                .params(Map.of("channel", "email"))
                .build();

        return PipelineVisualConfig.builder()
                .version(1)
                .stages(List.of(
                        stage("DISPONIBLE", "Disponible", 0, "#22C55E", true, false),
                        stage("APARTADO", "Apartado", 1, "#F59E0B", false, false),
                        stage("RESERVADO", "Reservado", 2, "#3B82F6", false, false),
                        stage("VENDIDO", "Vendido", 3, "#6B7280", false, true)))
                .transitions(List.of(
                        transition("disponible-a-apartado", "DISPONIBLE", "APARTADO", "Apartar",
                                List.of(createApartado, notify)),
                        transition("apartado-a-vendido", "APARTADO", "VENDIDO", "Vender",
                                List.of(notify)),
                        transition("apartado-a-disponible", "APARTADO", "DISPONIBLE", "Liberar",
                                List.of(notify)),
                        transition("disponible-a-reservado", "DISPONIBLE", "RESERVADO", "Reservar",
                                List.of()),
                        transition("reservado-a-disponible", "RESERVADO", "DISPONIBLE", "Liberar",
                                List.of()),
                        transition("reservado-a-apartado", "RESERVADO", "APARTADO", "Apartar",
                                List.of(createApartado, notify))))
                .uiConfig(PipelineVisualConfig.KanbanUiConfig.builder()
                        .cardFields(List.of("numeroLote", "manzana", "precioFinal", "estado"))
                        .dragDropEnabled(true)
                        .build())
                .build();
    }

    private static PipelineVisualConfig.StageConfig stage(String id, String name, int order, String color,
                                                          boolean initial, boolean fin) {
        return PipelineVisualConfig.StageConfig.builder()
                .id(id)
                .name(name)
                .order(order)
                .color(color)
                .isInitial(initial)
                .isFinal(fin)
                .build();
    }

    private static PipelineVisualConfig.TransitionConfig transition(
            String id, String from, String to, String label,
            List<PipelineVisualConfig.ActionConfig> actions) {
        return PipelineVisualConfig.TransitionConfig.builder()
                .id(id)
                .fromStage(from)
                .toStage(to)
                .label(label)
                .actions(actions)
                .build();
    }
}
