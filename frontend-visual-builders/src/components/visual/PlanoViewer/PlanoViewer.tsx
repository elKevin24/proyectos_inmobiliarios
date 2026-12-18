import React, { useEffect, useMemo, useRef, useState } from "react"
import L from "leaflet"
import "leaflet/dist/leaflet.css"
import { Search, Filter } from "lucide-react"
import { Input } from "@/components/ui/input"
import {
  DEFAULT_PLANO_CONFIG,
  type PlanoFeature,
  type PlanoRenderData,
  type PlanoVisualConfig,
} from "@/types/visual-config/plano"
import { cn } from "@/utils/cn"

export interface PlanoViewerProps {
  config?: PlanoVisualConfig
  renderData?: PlanoRenderData
  features?: PlanoFeature[]
  onSelectFeature?: (feature: PlanoFeature) => void
  className?: string
}

const ESTADOS = ["DISPONIBLE", "APARTADO", "VENDIDO", "RESERVADO"] as const

export const PlanoViewer: React.FC<PlanoViewerProps> = ({
  config = DEFAULT_PLANO_CONFIG,
  renderData,
  features = [],
  onSelectFeature,
  className,
}) => {
  const mapContainerRef = useRef<HTMLDivElement | null>(null)
  const mapRef = useRef<L.Map | null>(null)
  const layerGroupRef = useRef<L.LayerGroup | null>(null)

  const [searchQuery, setSearchQuery] = useState("")
  const [selectedEstados, setSelectedEstados] = useState<string[]>([])

  const allFeatures = useMemo(() => {
    if (renderData) {
      return renderData.layers
        .filter((l) => l.visible)
        .flatMap((l) => l.features)
    }
    return features
  }, [renderData, features])

  const filteredFeatures = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    return allFeatures.filter((feat) => {
      if (selectedEstados.length > 0 && feat.estado && !selectedEstados.includes(feat.estado)) {
        return false
      }
      if (q) {
        const loteMatch = feat.numeroLote?.toLowerCase().includes(q)
        const mzMatch = feat.manzana?.toLowerCase().includes(q)
        const labelMatch = feat.label?.toLowerCase().includes(q)
        return Boolean(loteMatch || mzMatch || labelMatch)
      }
      return true
    })
  }, [allFeatures, searchQuery, selectedEstados])

  useEffect(() => {
    if (!mapContainerRef.current || mapRef.current) return
    const map = L.map(mapContainerRef.current, {
      center: [config.viewport?.lat ?? 19.4326, config.viewport?.lng ?? -99.1332],
      zoom: config.viewport?.zoom ?? 16,
      zoomControl: true,
    })

    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      attribution: "&copy; OpenStreetMap",
      maxZoom: 20,
    }).addTo(map)

    const group = L.layerGroup().addTo(map)
    mapRef.current = map
    layerGroupRef.current = group

    return () => {
      map.remove()
      mapRef.current = null
      layerGroupRef.current = null
    }
  }, [config.viewport?.lat, config.viewport?.lng, config.viewport?.zoom])

  useEffect(() => {
    const group = layerGroupRef.current
    if (!group) return
    group.clearLayers()

    for (const feat of filteredFeatures) {
      if (!feat.puntos || feat.puntos.length === 0) continue
      const style = feat.estado ? config.stateStyles?.[feat.estado] : undefined
      const fillColor = style?.fillColor ?? feat.fillColor ?? "#4CAF50"
      const strokeColor = style?.strokeColor ?? feat.strokeColor ?? fillColor
      const fillOpacity = style?.fillOpacity ?? feat.fillOpacity ?? 0.35
      const strokeOpacity = style?.strokeOpacity ?? feat.strokeOpacity ?? 1
      const weight = style?.strokeWidth ?? feat.strokeWidth ?? 2

      const latLngs: [number, number][] = feat.puntos.map((p) => [p.y, p.x])
      const shape =
        feat.puntos.length === 1
          ? L.circleMarker(latLngs[0], { color: strokeColor, fillColor, fillOpacity, radius: 6 })
          : L.polygon(latLngs, { color: strokeColor, fillColor, fillOpacity, opacity: strokeOpacity, weight })

      const title = feat.label ?? `Lote ${feat.numeroLote ?? "S/N"}`
      const details = [
        feat.manzana ? `Manzana: ${feat.manzana}` : null,
        feat.area ? `Área: ${feat.area} m²` : null,
        feat.estado ? `Estado: ${feat.estado}` : null,
      ]
        .filter(Boolean)
        .join("<br/>")

      shape.bindPopup(`<strong>${title}</strong>${details ? `<br/>${details}` : ""}`)
      if (feat.showLabel) {
        shape.bindTooltip(title, { direction: "center" })
      }
      if (onSelectFeature) {
        shape.on("click", () => onSelectFeature(feat))
      }
      shape.addTo(group)
    }
  }, [filteredFeatures, config.stateStyles, onSelectFeature])

  const toggleEstado = (estado: string) => {
    setSelectedEstados((prev) =>
      prev.includes(estado) ? prev.filter((e) => e !== estado) : [...prev, estado]
    )
  }

  return (
    <div className={cn("flex h-full w-full flex-col bg-background", className)}>
      {/* Filter & search bar */}
      <div className="flex flex-wrap items-center justify-between gap-2 border-b px-3 py-2 bg-card">
        <div className="relative w-64">
          <Search className="absolute left-2.5 top-2 h-3.5 w-3.5 text-muted-foreground" />
          <Input
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Buscar lote o manzana..."
            className="h-7 pl-8 text-xs"
          />
        </div>

        <div className="flex items-center gap-1.5 flex-wrap">
          <Filter className="h-3.5 w-3.5 text-muted-foreground mr-1" />
          {ESTADOS.map((estado) => {
            const active = selectedEstados.includes(estado)
            const color = config.stateStyles?.[estado]?.fillColor ?? "#4CAF50"
            return (
              <button
                key={estado}
                type="button"
                onClick={() => toggleEstado(estado)}
                className={cn(
                  "flex items-center gap-1.5 px-2 py-1 rounded-full border text-[11px] font-medium transition-colors",
                  active ? "bg-primary text-primary-foreground border-primary" : "bg-background hover:bg-muted"
                )}
              >
                <span className="h-2.5 w-2.5 rounded-full shrink-0" style={{ backgroundColor: color }} />
                {estado}
              </button>
            )
          })}
          <span className="text-xs text-muted-foreground ml-2">
            {filteredFeatures.length} / {allFeatures.length} lotes
          </span>
        </div>
      </div>

      {/* Map */}
      <div className="relative flex-1 min-h-0">
        <div ref={mapContainerRef} className="h-full w-full" />
      </div>
    </div>
  )
}
