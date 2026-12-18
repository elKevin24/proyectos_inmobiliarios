import React, { useEffect, useRef, useState, useCallback } from "react"
import { GridStack } from "gridstack"
import "gridstack/dist/gridstack.min.css"
import { RefreshCw } from "lucide-react"
import { Button } from "@/components/ui/button"
import { WidgetContent } from "@/components/visual/DashboardBuilder/WidgetContent"
import { visualConfigApi } from "@/services/visualConfigApi"
import {
  DEFAULT_DASHBOARD_CONFIG,
  type DashboardVisualConfig,
  type ResolvedWidgetData,
} from "@/types/visual-config/dashboard"
import { cn } from "@/utils/cn"

export interface DashboardRendererProps {
  configKey?: string
  config?: DashboardVisualConfig
}

export const DashboardRenderer: React.FC<DashboardRendererProps> = ({
  configKey = "default",
  config: externalConfig,
}) => {
  const gridContainerRef = useRef<HTMLDivElement | null>(null)
  const gridInstanceRef = useRef<GridStack | null>(null)

  const [fetchedConfig, setFetchedConfig] = useState<DashboardVisualConfig>(DEFAULT_DASHBOARD_CONFIG)
  const config = externalConfig ?? fetchedConfig
  const [resolvedMap, setResolvedMap] = useState<Record<string, ResolvedWidgetData>>({})
  const [loading, setLoading] = useState(false)

  const fetchResolvedData = useCallback(async () => {
    setLoading(true)
    try {
      const res = await visualConfigApi.resolveDashboard(configKey)
      const map: Record<string, ResolvedWidgetData> = {}
      for (const w of res.widgets) {
        map[w.widgetId] = w
      }
      setResolvedMap(map)
    } catch {
      // Standalone mode without backend
    } finally {
      setLoading(false)
    }
  }, [configKey])

  useEffect(() => {
    if (!externalConfig) {
      visualConfigApi
        .getDashboardDefault()
        .then((dto) => {
          if (dto?.configJson) setFetchedConfig(dto.configJson)
        })
        .catch(() => {})
    }
    fetchResolvedData()
  }, [externalConfig, fetchResolvedData])

  // Auto-refresh interval if configured
  useEffect(() => {
    const intervalSec = config.global?.globalRefreshInterval ?? 0
    if (intervalSec <= 0) return
    const timer = window.setInterval(fetchResolvedData, intervalSec * 1000)
    return () => window.clearInterval(timer)
  }, [config.global?.globalRefreshInterval, fetchResolvedData])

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
        staticGrid: true,
      },
      gridContainerRef.current
    )
    gridInstanceRef.current = grid
    return () => {
      grid.destroy(false)
      gridInstanceRef.current = null
    }
  }, [config])

  return (
    <div className="flex h-full w-full flex-col bg-background">
      <div className="flex items-center justify-between border-b px-4 py-2.5 bg-card">
        <div>
          <h1 className="text-sm font-semibold">{config.global?.title ?? "Dashboard Ejecutivo"}</h1>
          {config.global?.description && (
            <p className="text-xs text-muted-foreground">{config.global.description}</p>
          )}
        </div>
        <Button type="button" variant="outline" size="sm" onClick={fetchResolvedData} disabled={loading}>
          <RefreshCw className={cn("h-3.5 w-3.5 mr-1.5", loading && "animate-spin")} />
          Actualizar
        </Button>
      </div>

      <div className="flex-1 overflow-y-auto p-4 bg-muted/20">
        <div ref={gridContainerRef} className="grid-stack">
          {config.widgets.map((widget) => {
            const pos = widget.position ?? { x: 0, y: 0, w: 4, h: 3 }
            return (
              <div
                key={widget.id}
                className="grid-stack-item"
                gs-id={widget.id}
                gs-x={pos.x}
                gs-y={pos.y}
                gs-w={pos.w}
                gs-h={pos.h}
              >
                <div className="grid-stack-item-content flex flex-col rounded-lg border bg-card shadow-sm overflow-hidden">
                  <div className="px-3 py-1.5 border-b bg-muted/30 text-xs font-semibold truncate">
                    {widget.title}
                  </div>
                  <div className="flex-1 min-h-0 p-3">
                    <WidgetContent widget={widget} resolved={resolvedMap[widget.id]} />
                  </div>
                </div>
              </div>
            )
          })}
        </div>
      </div>
    </div>
  )
}
