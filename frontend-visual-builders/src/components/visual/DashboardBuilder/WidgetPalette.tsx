import React from "react"
import { BarChart3, Hash, Table, Map, List, Gauge, Plus } from "lucide-react"
import { Button } from "@/components/ui/button"
import { useDashboardBuilderStore } from "@/stores/dashboardBuilderStore"
import type { MetricDefinition, WidgetConfig, WidgetType } from "@/types/visual-config/dashboard"

interface WidgetTemplate {
  type: WidgetType
  label: string
  description: string
  icon: React.ReactNode
  defaultSize: { w: number; h: number }
  defaultDataSource?: string
  defaultConfig: Record<string, unknown>
}

const TEMPLATES: WidgetTemplate[] = [
  {
    type: "kpi",
    label: "Tarjeta KPI",
    description: "Métrica numérica destacada",
    icon: <Hash className="h-4 w-4 text-blue-500" />,
    defaultSize: { w: 3, h: 2 },
    defaultDataSource: "ventas-resumen",
    defaultConfig: { valueKey: "totalVentas", format: "number", color: "#3B82F6" },
  },
  {
    type: "chart",
    label: "Gráfico",
    description: "Barras, líneas, área o pastel",
    icon: <BarChart3 className="h-4 w-4 text-emerald-500" />,
    defaultSize: { w: 6, h: 4 },
    defaultDataSource: "embudo-comercial",
    defaultConfig: { chartType: "bar", dataKey: "count", nameKey: "stage", seriesKey: "series" },
  },
  {
    type: "table",
    label: "Tabla de Datos",
    description: "Tabla tabular por proyecto",
    icon: <Table className="h-4 w-4 text-purple-500" />,
    defaultSize: { w: 12, h: 4 },
    defaultDataSource: "proyectos-estadisticas",
    defaultConfig: { rowsKey: "rows", columns: ["nombre", "totalTerrenos", "disponibles", "vendidos"] },
  },
  {
    type: "map",
    label: "Mapa / Plano",
    description: "Visor interactivo de lotes",
    icon: <Map className="h-4 w-4 text-amber-500" />,
    defaultSize: { w: 6, h: 4 },
    defaultConfig: {},
  },
  {
    type: "progress",
    label: "Progreso",
    description: "Barra de avance de meta",
    icon: <Gauge className="h-4 w-4 text-cyan-500" />,
    defaultSize: { w: 4, h: 2 },
    defaultDataSource: "ventas-resumen",
    defaultConfig: { valueKey: "tasaConversion", max: 100 },
  },
  {
    type: "list",
    label: "Lista",
    description: "Listado de tarjetas",
    icon: <List className="h-4 w-4 text-slate-500" />,
    defaultSize: { w: 4, h: 4 },
    defaultConfig: {},
  },
]

interface WidgetPaletteProps {
  metrics: MetricDefinition[]
}

export const WidgetPalette: React.FC<WidgetPaletteProps> = ({ metrics }) => {
  const { config, addWidget } = useDashboardBuilderStore()

  const handleAdd = (tpl: WidgetTemplate) => {
    const maxY = config.widgets.reduce((acc, w) => Math.max(acc, (w.position?.y ?? 0) + (w.position?.h ?? 2)), 0)
    const id = `${tpl.type}_${Date.now().toString(36)}`
    const widget: WidgetConfig = {
      id,
      title: tpl.label,
      type: tpl.type,
      dataSource: tpl.defaultDataSource ?? metrics[0]?.id,
      position: {
        x: 0,
        y: maxY,
        w: tpl.defaultSize.w,
        h: tpl.defaultSize.h,
        minW: 2,
        minH: 2,
      },
      config: tpl.defaultConfig,
      refreshInterval: 60,
      exportable: true,
      mobileVisible: true,
    }
    addWidget(widget)
  }

  return (
    <div className="flex flex-col gap-2">
      <div className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        Paleta de Widgets
      </div>
      <div className="flex flex-col gap-1.5">
        {TEMPLATES.map((tpl) => (
          <div
            key={tpl.type}
            className="flex items-center justify-between gap-2 rounded-md border p-2 bg-background hover:bg-muted/40"
          >
            <div className="flex items-center gap-2 min-w-0">
              {tpl.icon}
              <div className="min-w-0">
                <div className="text-xs font-medium truncate">{tpl.label}</div>
                <div className="text-[11px] text-muted-foreground truncate">{tpl.description}</div>
              </div>
            </div>
            <Button
              type="button"
              size="sm"
              variant="ghost"
              className="h-7 w-7 p-0 shrink-0"
              onClick={() => handleAdd(tpl)}
              aria-label={`Agregar widget ${tpl.label}`}
            >
              <Plus className="h-3.5 w-3.5" />
            </Button>
          </div>
        ))}
      </div>
    </div>
  )
}
