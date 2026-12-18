package com.inmobiliaria.terrenos.application.dto.visual;

import com.inmobiliaria.terrenos.application.dto.plano.CoordenadasPlano;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Datos de render del plano producidos por PlanoEngine: capas visibles
 * con sus features ya estilizadas según la configuración visual.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos de render del plano (capas + features estilizadas)")
public class PlanoRenderData {

    @Builder.Default
    private List<Layer> layers = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Capa del plano renderizada")
    public static class Layer {
        private String id;
        private String name;
        private Integer order;
        private Boolean visible;
        private Boolean locked;

        @Builder.Default
        private List<Feature> features = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Terreno renderizable con estilo resuelto")
    public static class Feature {
        private Long terrenoId;
        private String numeroLote;
        private String manzana;
        private EstadoTerreno estado;
        private List<CoordenadasPlano.Punto> puntos;
        private String tipo;

        private String fillColor;
        private String strokeColor;
        private Double fillOpacity;
        private Double strokeOpacity;
        private Integer strokeWidth;
        private Boolean showLabel;
        private String label;
    }
}
