import React, { useState } from "react"
import { Eye, EyeOff, Lock, Unlock, Plus, Layers, ArrowUp, ArrowDown } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { usePlanoEditorStore } from "@/stores/planoEditorStore"
import type { LayerConfig } from "@/types/visual-config/plano"
import { cn } from "@/utils/cn"

export const LayerManager: React.FC = () => {
  const {
    config,
    selectedLayerId,
    setSelectedLayerId,
    toggleLayerVisibility,
    toggleLayerLock,
    updateLayer,
    addLayer,
    reorderLayers,
  } = usePlanoEditorStore()

  const [newLayerName, setNewLayerName] = useState("")
  const [showAdd, setShowAdd] = useState(false)

  const sortedLayers = [...config.layers].sort((a, b) => (a.order ?? 0) - (b.order ?? 0))

  const handleAddLayer = (e: React.FormEvent) => {
    e.preventDefault()
    const trimmed = newLayerName.trim()
    if (!trimmed) return
    const id = trimmed
      .toLowerCase()
      .replace(/[^a-z0-9_-]+/g, "_")
      .replace(/^[^a-z]+/, "layer_")
    const nextOrder = sortedLayers.length > 0 ? (sortedLayers[sortedLayers.length - 1].order ?? 0) + 10 : 0
    const newLayer: LayerConfig = {
      id: `${id}_${Date.now().toString(36)}`,
      name: trimmed.slice(0, 50),
      type: "polygon",
      order: nextOrder,
      visible: true,
      locked: false,
      opacity: 1.0,
      lineStyle: "solid",
      lineWidth: 2,
      showLabels: true,
      dataSource: "custom",
    }
    addLayer(newLayer)
    setNewLayerName("")
    setShowAdd(false)
  }

  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          <Layers className="h-3.5 w-3.5" />
          Capas ({sortedLayers.length})
        </div>
        <Button
          type="button"
          variant="ghost"
          size="sm"
          className="h-7 px-2 text-xs"
          onClick={() => setShowAdd((v) => !v)}
          aria-label="Agregar capa"
        >
          <Plus className="h-3.5 w-3.5 mr-1" />
          Nueva
        </Button>
      </div>

      {showAdd && (
        <form onSubmit={handleAddLayer} className="flex gap-1.5 p-2 rounded border bg-muted/40">
          <Input
            value={newLayerName}
            onChange={(e) => setNewLayerName(e.target.value)}
            placeholder="Nombre de capa..."
            className="h-7 text-xs"
          />
          <Button type="submit" size="sm" className="h-7 px-2 text-xs">
            Crear
          </Button>
        </form>
      )}

      <div className="flex flex-col gap-1">
        {sortedLayers.map((layer, idx) => {
          const isSelected = layer.id === selectedLayerId
          return (
            <div
              key={layer.id}
              onClick={() => setSelectedLayerId(layer.id)}
              className={cn(
                "flex flex-col gap-1.5 rounded-md border p-2 cursor-pointer transition-colors",
                isSelected ? "border-primary bg-primary/5" : "border-border hover:bg-muted/50"
              )}
            >
              <div className="flex items-center justify-between gap-1">
                <div className="flex items-center gap-1.5 min-w-0">
                  <span className="text-xs font-medium truncate">{layer.name}</span>
                  <span className="text-[10px] px-1.5 py-0.5 rounded bg-muted text-muted-foreground">
                    {layer.type}
                  </span>
                </div>
                <div className="flex items-center gap-0.5 shrink-0">
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    className="h-6 w-6 p-0"
                    disabled={idx === 0}
                    onClick={(e) => {
                      e.stopPropagation()
                      reorderLayers(idx, idx - 1)
                    }}
                    aria-label={`Subir capa ${layer.name}`}
                  >
                    <ArrowUp className="h-3 w-3" />
                  </Button>
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    className="h-6 w-6 p-0"
                    disabled={idx === sortedLayers.length - 1}
                    onClick={(e) => {
                      e.stopPropagation()
                      reorderLayers(idx, idx + 1)
                    }}
                    aria-label={`Bajar capa ${layer.name}`}
                  >
                    <ArrowDown className="h-3 w-3" />
                  </Button>
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    className="h-6 w-6 p-0"
                    onClick={(e) => {
                      e.stopPropagation()
                      toggleLayerVisibility(layer.id)
                    }}
                    aria-label={layer.visible ? `Ocultar ${layer.name}` : `Mostrar ${layer.name}`}
                  >
                    {layer.visible ? <Eye className="h-3.5 w-3.5" /> : <EyeOff className="h-3.5 w-3.5 text-muted-foreground" />}
                  </Button>
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    className="h-6 w-6 p-0"
                    onClick={(e) => {
                      e.stopPropagation()
                      toggleLayerLock(layer.id)
                    }}
                    aria-label={layer.locked ? `Desbloquear ${layer.name}` : `Bloquear ${layer.name}`}
                  >
                    {layer.locked ? <Lock className="h-3.5 w-3.5 text-amber-600" /> : <Unlock className="h-3.5 w-3.5 text-muted-foreground" />}
                  </Button>
                </div>
              </div>

              {isSelected && (
                <div className="flex items-center gap-2 pt-1 border-t border-border/50" onClick={(e) => e.stopPropagation()}>
                  <Label className="text-[11px] text-muted-foreground shrink-0">Opacidad</Label>
                  <input
                    type="range"
                    min={0}
                    max={1}
                    step={0.1}
                    value={layer.opacity ?? 1}
                    onChange={(e) => updateLayer(layer.id, { opacity: parseFloat(e.target.value) })}
                    className="w-full h-1.5 accent-primary"
                  />
                  <span className="text-[11px] tabular-nums w-7 text-right">
                    {Math.round((layer.opacity ?? 1) * 100)}%
                  </span>
                </div>
              )}
            </div>
          )
        })}
      </div>
    </div>
  )
}
