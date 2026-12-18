import React, { useEffect, useRef, useState } from "react"
import L from "leaflet"
import "leaflet/dist/leaflet.css"
import "@geoman-io/leaflet-geoman-free"
import "@geoman-io/leaflet-geoman-free/dist/leaflet-geoman.css"
import {
  Pentagon,
  Square,
  Circle,
  MapPin,
  Pencil,
  Ruler,
  Undo2,
  Redo2,
  Save,
  RotateCcw,
} from "lucide-react"
import { Button } from "@/components/ui/button"
import { Separator } from "@/components/ui/separator"
import { LayerManager } from "./LayerManager"
import { StylePanel } from "./StylePanel"
import { CvSuggestionsPanel } from "./CvSuggestionsPanel"
import { usePlanoEditorStore } from "@/stores/planoEditorStore"
import { visualConfigApi } from "@/services/visualConfigApi"
import type { PlanoFeature, PlanoVisualConfig, PuntoPlano } from "@/types/visual-config/plano"
import { cn } from "@/utils/cn"

export interface PlanoEditorProps {
  proyectoId?: number
  onSave?: (config: PlanoVisualConfig) => Promise<void> | void
}

export const PlanoEditor: React.FC<PlanoEditorProps> = ({ proyectoId, onSave }) => {
  const mapContainerRef = useRef<HTMLDivElement | null>(null)
  const mapRef = useRef<L.Map | null>(null)
  const layerGroupRef = useRef<L.LayerGroup | null>(null)

  const {
    config,
    drawnFeatures,
    activeTool,
    setActiveTool,
    addFeatureToLayer,
    loadConfig,
    undo,
    redo,
    canUndo,
    canRedo,
    isDirty,
    markClean,
    reset,
  } = usePlanoEditorStore()

  const [saving, setSaving] = useState(false)
  const [statusMessage, setStatusMessage] = useState<string | null>(null)
  const [activeTab, setActiveTab] = useState<"layers" | "styles" | "cv">("layers")

  // Load config from backend when proyectoId is provided
  useEffect(() => {
    if (!proyectoId) return
    visualConfigApi
      .getPlanoConfig(proyectoId)
      .then((dto) => {
        if (dto?.configJson) {
          loadConfig(dto.configJson, proyectoId)
        }
      })
      .catch(() => {
        // Keep local default config if backend is unreachable in standalone mode
      })
  }, [proyectoId, loadConfig])

  // Initialize Leaflet + Geoman
  useEffect(() => {
    if (!mapContainerRef.current || mapRef.current) return

    const lat = config.viewport?.lat ?? 19.4326
    const lng = config.viewport?.lng ?? -99.1332
    const zoom = config.viewport?.zoom ?? 16

    const map = L.map(mapContainerRef.current, {
      center: [lat, lng],
      zoom,
      zoomControl: true,
    })

    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      attribution: "&copy; OpenStreetMap",
      maxZoom: 20,
    }).addTo(map)

    const group = L.layerGroup().addTo(map)
    mapRef.current = map
    layerGroupRef.current = group

    if (map.pm) {
      map.pm.setLang("es")
      map.pm.addControls({
        position: "topleft",
        drawPolygon: config.tools?.polygon ?? true,
        drawRectangle: config.tools?.rectangle ?? true,
        drawCircle: config.tools?.circle ?? false,
        drawMarker: config.tools?.marker ?? true,
        drawPolyline: true,
        editMode: config.tools?.editVertices ?? true,
        dragMode: true,
        removalMode: true,
      })

      map.on("pm:create", (e: any) => {
        const layer = e.layer
        const targetId = usePlanoEditorStore.getState().selectedLayerId ?? "lotes"
        const targetLayer = usePlanoEditorStore
          .getState()
          .config.layers.find((l) => l.id === targetId)

        if (targetLayer?.locked) {
          map.removeLayer(layer)
          setStatusMessage(`La capa "${targetLayer.name}" está bloqueada`)
          return
        }

        let puntos: PuntoPlano[] = []
        if (typeof layer.getLatLngs === "function") {
          const raw = layer.getLatLngs()
          const ring = Array.isArray(raw[0]) ? raw[0] : raw
          puntos = ring.map((pt: L.LatLng) => ({ x: pt.lng, y: pt.lat }))
        } else if (typeof layer.getLatLng === "function") {
          const pt = layer.getLatLng()
          puntos = [{ x: pt.lng, y: pt.lat }]
        }

        if (puntos.length > 0) {
          const style = usePlanoEditorStore.getState().config.stateStyles?.DISPONIBLE
          const feature: PlanoFeature = {
            estado: "DISPONIBLE",
            puntos,
            tipo: e.shape?.toLowerCase() ?? "polygon",
            fillColor: style?.fillColor ?? "#4CAF50",
            strokeColor: style?.strokeColor ?? "#4CAF50",
            fillOpacity: style?.fillOpacity ?? 0.3,
            strokeOpacity: style?.strokeOpacity ?? 1.0,
            strokeWidth: style?.strokeWidth ?? 2,
            showLabel: style?.showLabel ?? true,
          }
          addFeatureToLayer(targetId, feature)
        }
        map.removeLayer(layer)
      })
    }

    return () => {
      map.remove()
      mapRef.current = null
      layerGroupRef.current = null
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // Sync rendered features & layer visibility/opacity
  useEffect(() => {
    const group = layerGroupRef.current
    if (!group) return
    group.clearLayers()

    const sortedLayers = [...config.layers].sort((a, b) => (a.order ?? 0) - (b.order ?? 0))
    for (const layerCfg of sortedLayers) {
      if (!layerCfg.visible) continue
      const features = drawnFeatures[layerCfg.id] ?? []
      for (const feat of features) {
        if (!feat.puntos || feat.puntos.length === 0) continue
        const style = feat.estado ? config.stateStyles?.[feat.estado] : undefined
        const fillColor = style?.fillColor ?? feat.fillColor ?? layerCfg.defaultColor ?? "#4CAF50"
        const strokeColor = style?.strokeColor ?? feat.strokeColor ?? fillColor
        const fillOpacity = (style?.fillOpacity ?? feat.fillOpacity ?? 0.3) * (layerCfg.opacity ?? 1)
        const strokeOpacity = (style?.strokeOpacity ?? feat.strokeOpacity ?? 1) * (layerCfg.opacity ?? 1)
        const weight = style?.strokeWidth ?? feat.strokeWidth ?? layerCfg.lineWidth ?? 2

        const latLngs: [number, number][] = feat.puntos.map((p) => [p.y, p.x])
        const poly =
          feat.puntos.length === 1
            ? L.circleMarker(latLngs[0], { color: strokeColor, fillColor, fillOpacity, radius: 6 })
            : layerCfg.type === "polyline"
            ? L.polyline(latLngs, { color: strokeColor, opacity: strokeOpacity, weight })
            : L.polygon(latLngs, { color: strokeColor, fillColor, fillOpacity, opacity: strokeOpacity, weight })

        if ((feat.showLabel ?? layerCfg.showLabels) && (feat.label || feat.numeroLote)) {
          poly.bindTooltip(feat.label ?? `Lote ${feat.numeroLote}`, { permanent: false, direction: "center" })
        }
        poly.addTo(group)
      }
    }
  }, [config, drawnFeatures])

  const activateTool = (tool: string, pmShape?: string) => {
    setActiveTool(tool)
    const map = mapRef.current
    if (!map?.pm) return
    map.pm.disableDraw()
    if (tool === "edit") {
      map.pm.enableGlobalEditMode()
    } else {
      map.pm.disableGlobalEditMode()
      if (pmShape) {
        map.pm.enableDraw(pmShape as any, {
          snappable: config.snap?.vertices ?? true,
          snapDistance: config.snap?.tolerance ?? 10,
        })
      }
    }
  }

  const handleSave = async () => {
    setSaving(true)
    setStatusMessage(null)
    try {
      if (onSave) {
        await onSave(config)
      } else if (proyectoId) {
        await visualConfigApi.savePlanoConfig(proyectoId, config)
      }
      markClean()
      setStatusMessage("Configuración de plano guardada")
    } catch (err) {
      setStatusMessage(err instanceof Error ? err.message : "Error al guardar")
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="flex h-full w-full flex-col bg-background">
      {/* Toolbar */}
      <div className="flex items-center justify-between border-b px-3 py-2 bg-card">
        <div className="flex items-center gap-1">
          <span className="text-sm font-semibold mr-2">Plano Editor</span>
          <Separator orientation="vertical" className="h-5 mx-1" />
          <Button
            type="button"
            variant={activeTool === "polygon" ? "default" : "ghost"}
            size="sm"
            onClick={() => activateTool("polygon", "Polygon")}
            disabled={config.tools?.polygon === false}
            title="Dibujar Polígono"
          >
            <Pentagon className="h-4 w-4 mr-1" />
            Polígono
          </Button>
          <Button
            type="button"
            variant={activeTool === "rectangle" ? "default" : "ghost"}
            size="sm"
            onClick={() => activateTool("rectangle", "Rectangle")}
            disabled={config.tools?.rectangle === false}
            title="Dibujar Rectángulo"
          >
            <Square className="h-4 w-4 mr-1" />
            Rectángulo
          </Button>
          <Button
            type="button"
            variant={activeTool === "circle" ? "default" : "ghost"}
            size="sm"
            onClick={() => activateTool("circle", "Circle")}
            disabled={config.tools?.circle === false}
            title="Dibujar Círculo"
          >
            <Circle className="h-4 w-4 mr-1" />
            Círculo
          </Button>
          <Button
            type="button"
            variant={activeTool === "marker" ? "default" : "ghost"}
            size="sm"
            onClick={() => activateTool("marker", "Marker")}
            disabled={config.tools?.marker === false}
            title="Marcador"
          >
            <MapPin className="h-4 w-4 mr-1" />
            Punto
          </Button>
          <Button
            type="button"
            variant={activeTool === "edit" ? "default" : "ghost"}
            size="sm"
            onClick={() => activateTool("edit")}
            disabled={config.tools?.editVertices === false}
            title="Editar Vértices"
          >
            <Pencil className="h-4 w-4 mr-1" />
            Editar
          </Button>
          <Button
            type="button"
            variant={activeTool === "measure" ? "default" : "ghost"}
            size="sm"
            onClick={() => activateTool("measure", "Line")}
            disabled={config.tools?.measure === false}
            title="Medir"
          >
            <Ruler className="h-4 w-4 mr-1" />
            Medir
          </Button>
        </div>

        <div className="flex items-center gap-1.5">
          {statusMessage && (
            <span className="text-xs text-muted-foreground mr-2">{statusMessage}</span>
          )}
          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={undo}
            disabled={!canUndo()}
            aria-label="Deshacer"
          >
            <Undo2 className="h-4 w-4" />
          </Button>
          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={redo}
            disabled={!canRedo()}
            aria-label="Rehacer"
          >
            <Redo2 className="h-4 w-4" />
          </Button>
          <Button type="button" variant="ghost" size="sm" onClick={reset} aria-label="Restablecer">
            <RotateCcw className="h-4 w-4" />
          </Button>
          <Button
            type="button"
            size="sm"
            onClick={handleSave}
            disabled={saving}
          >
            <Save className="h-4 w-4 mr-1" />
            {saving ? "Guardando..." : isDirty ? "Guardar*" : "Guardar"}
          </Button>
        </div>
      </div>

      {/* Main workspace */}
      <div className="flex flex-1 min-h-0">
        {/* Map Canvas */}
        <div className="relative flex-1 min-w-0">
          <div ref={mapContainerRef} className="h-full w-full" />
          {config.grid?.visible && (
            <div
              className="pointer-events-none absolute inset-0 z-[400]"
              style={{
                backgroundSize: `${config.grid.cellSize ?? 50}px ${config.grid.cellSize ?? 50}px`,
                backgroundImage: `linear-gradient(to right, ${config.grid.color ?? "#E5E7EB"} 1px, transparent 1px), linear-gradient(to bottom, ${config.grid.color ?? "#E5E7EB"} 1px, transparent 1px)`,
                opacity: 0.45,
              }}
            />
          )}
        </div>

        {/* Right Sidebar */}
        <aside className="w-80 border-l bg-card flex flex-col min-h-0">
          <div className="grid grid-cols-3 border-b text-xs font-medium">
            {(
              [
                ["layers", "Capas"],
                ["styles", "Estilos"],
                ["cv", "CV Engine"],
              ] as const
            ).map(([tabId, label]) => (
              <button
                key={tabId}
                type="button"
                onClick={() => setActiveTab(tabId)}
                className={cn(
                  "py-2 text-center border-b-2 transition-colors",
                  activeTab === tabId
                    ? "border-primary text-primary font-semibold"
                    : "border-transparent text-muted-foreground hover:text-foreground"
                )}
              >
                {label}
              </button>
            ))}
          </div>
          <div className="flex-1 overflow-y-auto p-3">
            {activeTab === "layers" && <LayerManager />}
            {activeTab === "styles" && <StylePanel />}
            {activeTab === "cv" && <CvSuggestionsPanel />}
          </div>
        </aside>
      </div>
    </div>
  )
}
