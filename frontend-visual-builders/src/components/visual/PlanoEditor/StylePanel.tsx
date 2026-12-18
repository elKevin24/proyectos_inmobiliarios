import React from "react"
import { Palette, Magnet, Grid3X3 } from "lucide-react"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Separator } from "@/components/ui/separator"
import { usePlanoEditorStore } from "@/stores/planoEditorStore"

const ESTADOS = ["DISPONIBLE", "APARTADO", "VENDIDO", "RESERVADO"] as const

export const StylePanel: React.FC = () => {
  const { config, selectedLayerId, updateLayer, updateStateStyle, updateSnap, updateGrid } =
    usePlanoEditorStore()

  const selectedLayer = config.layers.find((l) => l.id === selectedLayerId)

  return (
    <div className="flex flex-col gap-3">
      {selectedLayer && (
        <div className="flex flex-col gap-2">
          <div className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
            Capa: {selectedLayer.name}
          </div>
          <div className="flex flex-col gap-1">
            <Label className="text-xs">Plantilla de etiqueta</Label>
            <Input
              value={selectedLayer.labelTemplate ?? ""}
              onChange={(e) => updateLayer(selectedLayer.id, { labelTemplate: e.target.value })}
              placeholder="Lote {{numeroLote}} - {{area}}m²"
              className="h-7 text-xs"
            />
          </div>
          <label className="flex items-center gap-2 text-xs cursor-pointer">
            <input
              type="checkbox"
              checked={selectedLayer.showLabels ?? true}
              onChange={(e) => updateLayer(selectedLayer.id, { showLabels: e.target.checked })}
            />
            Mostrar etiquetas
          </label>
        </div>
      )}

      <Separator />

      <div className="flex flex-col gap-2">
        <div className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          <Palette className="h-3.5 w-3.5" />
          Estilos por Estado
        </div>
        {ESTADOS.map((estado) => {
          const style = config.stateStyles?.[estado]
          return (
            <div key={estado} className="flex items-center justify-between gap-2 p-1.5 rounded border text-xs">
              <span className="font-medium truncate">{estado}</span>
              <div className="flex items-center gap-2 shrink-0">
                <input
                  type="color"
                  value={style?.fillColor ?? "#4CAF50"}
                  onChange={(e) =>
                    updateStateStyle(estado, {
                      fillColor: e.target.value,
                      strokeColor: e.target.value,
                    })
                  }
                  aria-label={`Color ${estado}`}
                  className="h-6 w-8 rounded border cursor-pointer p-0"
                />
                <input
                  type="number"
                  min={0}
                  max={1}
                  step={0.1}
                  value={style?.fillOpacity ?? 0.3}
                  onChange={(e) =>
                    updateStateStyle(estado, {
                      fillOpacity: Math.min(1, Math.max(0, parseFloat(e.target.value) || 0)),
                    })
                  }
                  aria-label={`Opacidad ${estado}`}
                  className="w-12 h-6 px-1 rounded border text-xs text-right"
                />
              </div>
            </div>
          )
        })}
      </div>

      <Separator />

      <div className="flex flex-col gap-2">
        <div className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          <Magnet className="h-3.5 w-3.5" />
          Snap y Grilla
        </div>
        <label className="flex items-center gap-2 text-xs cursor-pointer">
          <input
            type="checkbox"
            checked={config.snap?.vertices ?? true}
            onChange={(e) => updateSnap({ vertices: e.target.checked })}
          />
          Snap a vértices
        </label>
        <label className="flex items-center gap-2 text-xs cursor-pointer">
          <input
            type="checkbox"
            checked={config.snap?.edges ?? true}
            onChange={(e) => updateSnap({ edges: e.target.checked })}
          />
          Snap a bordes
        </label>
        <label className="flex items-center gap-2 text-xs cursor-pointer">
          <Grid3X3 className="h-3.5 w-3.5 text-muted-foreground" />
          <input
            type="checkbox"
            checked={config.grid?.visible ?? false}
            onChange={(e) => updateGrid({ visible: e.target.checked })}
          />
          Mostrar grilla
        </label>
      </div>
    </div>
  )
}
