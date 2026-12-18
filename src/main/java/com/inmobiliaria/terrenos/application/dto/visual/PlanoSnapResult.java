package com.inmobiliaria.terrenos.application.dto.visual;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resultado de aplicar snap a un punto del plano.
 * snappedTo: "VERTEX" | "EDGE" | "GRID" | null (sin ajuste).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Punto tras aplicar snap")
public class PlanoSnapResult {

    private Double x;
    private Double y;

    @Schema(description = "Tipo de ajuste aplicado", example = "VERTEX")
    private String snappedTo;

    @Schema(description = "Distancia al elemento de snap (unidades del plano)")
    private Double distance;
}
