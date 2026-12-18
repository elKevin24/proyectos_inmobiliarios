import { z } from "zod"

// ===== DASHBOARD SCHEMAS (Mirror of DashboardVisualConfig.java) =====

export const WidgetTypeSchema = z.enum(["kpi", "chart", "table", "map", "list", "progress", "custom"])
export const DataSourceTypeSchema = z.enum(["api", "sql", "derived", "static"])

export const WidgetPositionSchema = z.object({
  x: z.number().int().min(0),
  y: z.number().int().min(0),
  w: z.number().int().min(1).max(12),
  h: z.number().int().min(1).max(20),
  minW: z.number().int().min(1).default(2),
  minH: z.number().int().min(1).default(2),
  maxW: z.number().int().max(12).optional(),
  maxH: z.number().int().max(20).optional(),
})

export const WidgetConfigSchema = z.object({
  id: z.string().regex(/^[a-zA-Z][a-zA-Z0-9_-]*$/, "ID inválido"),
  title: z.string().min(1, "Título obligatorio").max(100),
  type: WidgetTypeSchema,
  dataSource: z.string().optional(),
  position: WidgetPositionSchema.optional(),
  config: z.record(z.string(), z.unknown()).optional(),
  refreshInterval: z.number().int().min(0).default(0),
  defaultFilters: z.record(z.string(), z.unknown()).optional(),
  exportable: z.boolean().default(true),
  mobileVisible: z.boolean().default(true),
})

export const GridLayoutConfigSchema = z.object({
  columns: z.number().int().min(1).max(24).default(12),
  rowHeight: z.number().int().min(10).default(60),
  gap: z.number().int().min(0).default(12),
  allowOverlap: z.boolean().default(false),
  compact: z.boolean().default(true),
})

export const DataSourceConfigSchema = z.object({
  id: z.string().regex(/^[a-zA-Z][a-zA-Z0-9_-]*$/),
  name: z.string().min(1).max(100),
  type: DataSourceTypeSchema,
  config: z.unknown().optional(),
  cacheTtl: z.number().int().min(0).default(300),
})

export const GlobalConfigSchema = z.object({
  title: z.string().optional(),
  description: z.string().optional(),
  theme: z.enum(["light", "dark", "auto"]).default("auto"),
  globalRefreshInterval: z.number().int().min(0).default(0),
  editable: z.boolean().default(true),
})

export const DashboardVisualConfigSchema = z.object({
  version: z.number().int().default(1),
  widgets: z.array(WidgetConfigSchema).min(1, "Debe haber al menos un widget"),
  grid: GridLayoutConfigSchema.optional(),
  dataSources: z.array(DataSourceConfigSchema).optional(),
  global: GlobalConfigSchema.optional(),
})

// ===== TYPES =====

export type WidgetType = z.infer<typeof WidgetTypeSchema>
export type WidgetPosition = z.infer<typeof WidgetPositionSchema>
export type WidgetConfig = z.infer<typeof WidgetConfigSchema>
export type GridLayoutConfig = z.infer<typeof GridLayoutConfigSchema>
export type DataSourceConfig = z.infer<typeof DataSourceConfigSchema>
export type GlobalConfig = z.infer<typeof GlobalConfigSchema>
export type DashboardVisualConfig = z.infer<typeof DashboardVisualConfigSchema>

export interface ResolvedWidgetData {
  widgetId: string
  title: string
  type: string
  dataSource?: string
  data?: unknown
  cached: boolean
  error?: string
}

export interface DashboardResolveResponse {
  configKey: string
  resolvedAt: string
  widgets: ResolvedWidgetData[]
}

export interface MetricDefinition {
  id: string
  name: string
  description: string
  category: string
}

// ===== DEFAULT CONFIG (Matches DashboardDefaultTemplate.java) =====

export const DEFAULT_DASHBOARD_CONFIG: DashboardVisualConfig = {
  version: 1,
  grid: {
    columns: 12,
    rowHeight: 60,
    gap: 12,
    allowOverlap: false,
    compact: true,
  },
  global: {
    title: "Dashboard Ejecutivo",
    description: "Resumen comercial y operativo multi-proyecto",
    theme: "auto",
    globalRefreshInterval: 60,
    editable: true,
  },
  dataSources: [
    { id: "ventas-resumen", name: "Resumen de Ventas", type: "api", cacheTtl: 300 },
    { id: "terrenos-estado", name: "Terrenos por Estado", type: "api", cacheTtl: 300 },
    { id: "embudo-comercial", name: "Embudo Comercial", type: "api", cacheTtl: 300 },
    { id: "apartados-resumen", name: "Resumen de Apartados", type: "api", cacheTtl: 180 },
    { id: "proyectos-estadisticas", name: "Estadísticas por Proyecto", type: "api", cacheTtl: 300 },
  ],
  widgets: [
    {
      id: "kpi-ventas-totales",
      title: "Ventas Totales",
      type: "kpi",
      dataSource: "ventas-resumen",
      position: { x: 0, y: 0, w: 3, h: 2, minW: 2, minH: 2 },
      config: { valueKey: "totalVentas", subtitleKey: "montoTotalVentas", format: "number", color: "#22C55E" },
      refreshInterval: 60,
      exportable: true,
      mobileVisible: true,
    },
    {
      id: "kpi-terrenos-disp",
      title: "Terrenos Disponibles",
      type: "kpi",
      dataSource: "terrenos-estado",
      position: { x: 3, y: 0, w: 3, h: 2, minW: 2, minH: 2 },
      config: { valueKey: "disponibles", subtitleKey: "totalTerrenos", format: "number", color: "#3B82F6" },
      refreshInterval: 60,
      exportable: true,
      mobileVisible: true,
    },
    {
      id: "kpi-tasa-conversion",
      title: "Tasa de Conversión",
      type: "kpi",
      dataSource: "ventas-resumen",
      position: { x: 6, y: 0, w: 3, h: 2, minW: 2, minH: 2 },
      config: { valueKey: "tasaConversion", suffix: "%", format: "percent", color: "#8B5CF6" },
      refreshInterval: 60,
      exportable: true,
      mobileVisible: true,
    },
    {
      id: "kpi-apartados",
      title: "Apartados Activos",
      type: "kpi",
      dataSource: "apartados-resumen",
      position: { x: 9, y: 0, w: 3, h: 2, minW: 2, minH: 2 },
      config: { valueKey: "activos", subtitleKey: "vencidos", format: "number", color: "#F59E0B" },
      refreshInterval: 60,
      exportable: true,
      mobileVisible: true,
    },
    {
      id: "chart-terrenos-estado",
      title: "Distribución de Terrenos",
      type: "chart",
      dataSource: "terrenos-estado",
      position: { x: 0, y: 2, w: 6, h: 4, minW: 2, minH: 2 },
      config: { chartType: "pie", dataKey: "value", nameKey: "name", seriesKey: "series" },
      refreshInterval: 60,
      exportable: true,
      mobileVisible: true,
    },
    {
      id: "chart-embudo",
      title: "Embudo Comercial",
      type: "chart",
      dataSource: "embudo-comercial",
      position: { x: 6, y: 2, w: 6, h: 4, minW: 2, minH: 2 },
      config: { chartType: "bar", dataKey: "count", nameKey: "stage", seriesKey: "series" },
      refreshInterval: 60,
      exportable: true,
      mobileVisible: true,
    },
    {
      id: "table-proyectos",
      title: "Resumen por Proyecto",
      type: "table",
      dataSource: "proyectos-estadisticas",
      position: { x: 0, y: 6, w: 12, h: 4, minW: 2, minH: 2 },
      config: {
        rowsKey: "rows",
        columns: ["nombre", "totalTerrenos", "disponibles", "vendidos", "porcentajeOcupacion"],
      },
      refreshInterval: 60,
      exportable: true,
      mobileVisible: true,
    },
  ],
}

export function validateDashboardConfig(config: unknown): {
  success: boolean
  data?: DashboardVisualConfig
  errors?: string[]
} {
  const result = DashboardVisualConfigSchema.safeParse(config)
  if (result.success) {
    return { success: true, data: result.data }
  }
  return {
    success: false,
    errors: result.error.issues.map((e) => `${e.path.join(".")}: ${e.message}`),
  }
}
