import React from "react"
import { Trash2 } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Separator } from "@/components/ui/separator"
import { useDashboardBuilderStore } from "@/stores/dashboardBuilderStore"
import type { MetricDefinition } from "@/types/visual-config/dashboard"

interface WidgetConfigPanelProps {
  metrics: MetricDefinition[]
}

export const WidgetConfigPanel: React.FC<WidgetConfigPanelProps> = ({ metrics }) => {
  const { config, selectedWidgetId, updateWidget, removeWidget } = useDashboardBuilderStore()
  const widget = config.widgets.find((w) => w.id === selectedWidgetId)

  if (!widget) {
    return (
      <div className="text-xs text-muted-foreground">
        Selecciona un widget en el grid para configurar sus propiedades y datasource.
      </div>
    )
  }

  const widgetCfg = (widget.config ?? {}) as Record<string, unknown>

  return (
    <div className="flex flex-col gap-3">
      <div className="flex items-center justify-between">
        <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          Propiedades ({widget.type})
        </span>
        <Button
          type="button"
          size="sm"
          variant="ghost"
          className="h-7 px-2 text-destructive"
          disabled={config.widgets.length <= 1}
          onClick={() => removeWidget(widget.id)}
          aria-label="Eliminar widget"
        >
          <Trash2 className="h-3.5 w-3.5" />
        </Button>
      </div>

      <div className="flex flex-col gap-1">
        <Label className="text-xs">Título</Label>
        <Input
          value={widget.title}
          onChange={(e) => updateWidget(widget.id, { title: e.target.value })}
          className="h-7 text-xs"
        />
      </div>

      <div className="flex flex-col gap-1">
        <Label className="text-xs">Datasource (Catálogo Seguro)</Label>
        <select
          value={widget.dataSource ?? ""}
          onChange={(e) => updateWidget(widget.id, { dataSource: e.target.value || undefined })}
          className="h-7 rounded-md border bg-background px-2 text-xs"
        >
          <option value="">-- Sin datasource --</option>
          {metrics.map((m) => (
            <option key={m.id} value={m.id}>
              {m.name} ({m.id})
            </option>
          ))}
        </select>
      </div>

      {widget.type === "chart" && (
        <div className="flex flex-col gap-1">
          <Label className="text-xs">Tipo de Gráfico</Label>
          <select
            value={String(widgetCfg.chartType ?? "bar")}
            onChange={(e) =>
              updateWidget(widget.id, {
                config: { ...widgetCfg, chartType: e.target.value },
              })
            }
            className="h-7 rounded-md border bg-background px-2 text-xs"
          >
            <option value="bar">Barras</option>
            <option value="line">Líneas</option>
            <option value="area">Área</option>
            <option value="pie">Pastel</option>
          </select>
        </div>
      )}

      {widget.type === "kpi" && (
        <>
          <div className="flex flex-col gap-1">
            <Label className="text-xs">Campo de valor (valueKey)</Label>
            <Input
              value={String(widgetCfg.valueKey ?? "")}
              onChange={(e) =>
                updateWidget(widget.id, {
                  config: { ...widgetCfg, valueKey: e.target.value },
                })
              }
              className="h-7 text-xs"
            />
          </div>
          <div className="flex flex-col gap-1">
            <Label className="text-xs">Color</Label>
            <input
              type="color"
              value={String(widgetCfg.color ?? "#3B82F6")}
              onChange={(e) =>
                updateWidget(widget.id, {
                  config: { ...widgetCfg, color: e.target.value },
                })
              }
              className="h-7 w-12 rounded border p-0 cursor-pointer"
            />
          </div>
        </>
      )}

      <Separator />

      <div className="flex flex-col gap-1">
        <Label className="text-xs">Auto-refresh (segundos, 0 = manual)</Label>
        <Input
          type="number"
          min={0}
          value={widget.refreshInterval ?? 0}
          onChange={(e) =>
            updateWidget(widget.id, { refreshInterval: Math.max(0, parseInt(e.target.value, 10) || 0) })
          }
          className="h-7 text-xs"
        />
      </div>
    </div>
  )
}
