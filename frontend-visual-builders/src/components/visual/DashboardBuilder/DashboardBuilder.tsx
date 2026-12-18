import React, { useEffect, useRef, useState, useCallback } from "react"
import { GridStack } from "gridstack"
import "gridstack/dist/gridstack.min.css"
import { RefreshCw, Save, Undo2, Redo2, RotateCcw, GripVertical } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Separator } from "@/components/ui/separator"
import { WidgetPalette } from "./WidgetPalette"
import { WidgetConfigPanel } from "./WidgetConfigPanel"
import { WidgetContent } from "./WidgetContent"
import { useDashboardBuilderStore } from "@/stores/dashboardBuilderStore"
import { visualConfigApi } from "@/services/visualConfigApi"
import type { DashboardVisualConfig, MetricDefinition } from "@/types/visual-config/dashboard"
import { cn } from "@/utils/cn"

const FALLBACK_METRICS: MetricDefinition[] = [
  { id: "ventas-resumen", name: "Resumen de Ventas", description: "KPIs de ventas", category: "kpi" },
  { id: "terrenos-estado", name: "Terrenos por Estado", description: "Distribución de lotes", category: "chart" },
  { id: "embudo-comercial", name: "Embudo Comercial", description: "Cotizaciones -> Apartados -> Ventas", category: "chart" },
  { id: "apartados-resumen", name: "Resumen de Apartados", description: "Apartados activos/vencidos", category: "kpi" },
  { id: "proyectos-estadisticas", name: "Estadísticas por Proyecto", description: "Tabla por proyecto", category: "table" },
]

export interface DashboardBuilderProps {
  configKey?: string
  onSave?: (config: DashboardVisualConfig) => Promise<void> | void
}

export const DashboardBuilder: React.FC<DashboardBuilderProps> = ({
  configKey = "default",
  onSave,
}) => {
  const gridContainerRef = useRef<HTMLDivElement | null>(null)
  const gridInstanceRef = useRef<GridStack | null>(null)

  const {
    config,
    resolvedWidgets,
    selectedWidgetId,
    setSelectedWidgetId,
    loadConfig,
    setResolvedWidgets,
    updateWidgetPosition,
    undo,
    redo,
    canUndo,
    canRedo,
    isDirty,
    markClean,
    reset,
  } = useDashboardBuilderStore()

  const [metrics, setMetrics] = useState<MetricDefinition[]>(FALLBACK_METRICS)
  const [saving, setSaving] = useState(false)
  const [refreshing, setRefreshing] = useState(false)
  const [statusMessage, setStatusMessage] = useState<string | null>(null)

  const refreshPreviewData = useCallback(
    async (cfg: DashboardVisualConfig) => {
      setRefreshing(true)
      try {
        const res = await visualConfigApi.resolveDashboardPreview(cfg)
        setResolvedWidgets(res.widgets)
      } catch {
        // Standalone mode without backend: keep existing resolved data
      } finally {
        setRefreshing(false)
      }
    },
    [setResolvedWidgets]
  )

  useEffect(() => {
    visualConfigApi
      .listDashboardMetrics()
      .then((list) => {
        if (list.length > 0) setMetrics(list)
      })
      .catch(() => {})

    visualConfigApi
      .getDashboardDefault()
      .then((dto) => {
        if (dto?.configJson) {
          loadConfig(dto.configJson, configKey)
          refreshPreviewData(dto.configJson)
        }
      })
      .catch(() => {})
  }, [configKey, loadConfig, refreshPreviewData])

  // Initialize / re-sync GridStack whenever widget list length changes
  useEffect(() => {
    if (!gridContainerRef.current) return
    if (gridInstanceRef.current) {
      gridInstanceRef.current.destroy(false)
      gridInstanceRef.current = null
    }

    const grid = GridStack.init(
      {
        column: config.grid?.columns ?? 12,
        cellHeight: config.grid?.rowHeight ?? 60,
        margin: (config.grid?.gap ?? 12) / 2,
        handle: ".gs-drag-handle",
      },
      gridContainerRef.current
    )

    grid.on("change", (_event: Event, items: any[]) => {
      if (!items) return
      for (const item of items) {
        const id = item.id as string | undefined
        if (id) {
          updateWidgetPosition(id, {
            x: item.x ?? 0,
            y: item.y ?? 0,
            w: item.w ?? 4,
            h: item.h ?? 3,
          })
        }
      }
    })

    gridInstanceRef.current = grid

    return () => {
      grid.destroy(false)
      gridInstanceRef.current = null
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [config.widgets.length, config.grid?.columns, config.grid?.rowHeight, config.grid?.gap])

  const handleSave = async () => {
    setSaving(true)
    setStatusMessage(null)
    try {
      if (onSave) {
        await onSave(config)
      } else {
        await visualConfigApi.saveDashboardConfig(configKey, config)
      }
      markClean()
      setStatusMessage("Dashboard guardado")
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
        <div className="flex items-center gap-2">
          <span className="text-sm font-semibold">Dashboard Builder</span>
          <Separator orientation="vertical" className="h-5" />
          <span className="text-xs text-muted-foreground">
            {config.global?.title ?? "Dashboard"} ({config.widgets.length} widgets)
          </span>
        </div>

        <div className="flex items-center gap-1.5">
          {statusMessage && (
            <span className="text-xs text-muted-foreground mr-2">{statusMessage}</span>
          )}
          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={() => refreshPreviewData(config)}
            disabled={refreshing}
          >
            <RefreshCw className={cn("h-4 w-4 mr-1", refreshing && "animate-spin")} />
            Actualizar
          </Button>
          <Button type="button" variant="ghost" size="sm" onClick={undo} disabled={!canUndo()} aria-label="Deshacer">
            <Undo2 className="h-4 w-4" />
          </Button>
          <Button type="button" variant="ghost" size="sm" onClick={redo} disabled={!canRedo()} aria-label="Rehacer">
            <Redo2 className="h-4 w-4" />
          </Button>
          <Button type="button" variant="ghost" size="sm" onClick={reset} aria-label="Restablecer">
            <RotateCcw className="h-4 w-4" />
          </Button>
          <Button type="button" size="sm" onClick={handleSave} disabled={saving}>
            <Save className="h-4 w-4 mr-1" />
            {saving ? "Guardando..." : isDirty ? "Guardar*" : "Guardar"}
          </Button>
        </div>
      </div>

      {/* Main layout */}
      <div className="flex flex-1 min-h-0">
        {/* Left Palette */}
        <aside className="w-64 border-r bg-card p-3 overflow-y-auto">
          <WidgetPalette metrics={metrics} />
        </aside>

        {/* Center GridStack Canvas */}
        <main className="flex-1 overflow-y-auto p-4 bg-muted/20">
          <div ref={gridContainerRef} className="grid-stack">
            {config.widgets.map((widget) => {
              const pos = widget.position ?? { x: 0, y: 0, w: 4, h: 3, minW: 2, minH: 2 }
              const isSelected = widget.id === selectedWidgetId
              const gsProps = {
                x: pos.x,
                y: pos.y,
                w: pos.w,
                h: pos.h,
                minW: pos.minW ?? 2,
                minH: pos.minH ?? 2,
              }
              return (
                <div
                  key={widget.id}
                  className="grid-stack-item"
                  gs-id={widget.id}
                  {...gsProps}
                >
                  <div
                    onClick={() => setSelectedWidgetId(widget.id)}
                    className={cn(
                      "grid-stack-item-content flex flex-col rounded-lg border bg-card shadow-sm overflow-hidden transition-colors",
                      isSelected ? "ring-2 ring-primary border-primary" : "border-border"
                    )}
                  >
                    <div className="gs-drag-handle flex items-center justify-between px-3 py-1.5 border-b bg-muted/40 cursor-move">
                      <div className="flex items-center gap-1.5 min-w-0">
                        <GripVertical className="h-3.5 w-3.5 text-muted-foreground shrink-0" />
                        <span className="text-xs font-semibold truncate">{widget.title}</span>
                      </div>
                      <span className="text-[10px] uppercase text-muted-foreground">{widget.type}</span>
                    </div>
                    <div className="flex-1 min-h-0 p-3">
                      <WidgetContent widget={widget} resolved={resolvedWidgets[widget.id]} />
                    </div>
                  </div>
                </div>
              )
            })}
          </div>
        </main>

        {/* Right Config Panel */}
        <aside className="w-72 border-l bg-card p-3 overflow-y-auto">
          <WidgetConfigPanel metrics={metrics} />
        </aside>
      </div>
    </div>
  )
}
