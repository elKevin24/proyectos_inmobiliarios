import { z } from "zod"

// ===== PLANO SCHEMAS (Mirror of PlanoVisualConfig.java) =====

export const LayerTypeSchema = z.enum(["polygon", "polyline", "point", "image", "grid"])
export const LineStyleSchema = z.enum(["solid", "dashed", "dotted"])
export const LayerDataSourceSchema = z.enum(["terrenos", "areas_comunes", "vias", "equipamiento", "custom"])

export const LayerConfigSchema = z.object({
  id: z.string().regex(/^[a-zA-Z][a-zA-Z0-9_-]*$/, "ID debe ser alfanumérico, guiones o underscore"),
  name: z.string().min(1, "Nombre es obligatorio").max(50, "Nombre máx 50 caracteres"),
  type: LayerTypeSchema,
  order: z.number().int().default(0),
  visible: z.boolean().default(true),
  locked: z.boolean().default(false),
  opacity: z.number().min(0).max(1).default(1.0),
  defaultColor: z.string().optional(),
  lineStyle: LineStyleSchema.default("solid"),
  lineWidth: z.number().int().min(1).max(20).default(2),
  showLabels: z.boolean().default(true),
  labelTemplate: z.string().optional(),
  editableFields: z.array(z.string()).optional(),
  dataSource: LayerDataSourceSchema.default("custom"),
  defaultFilter: z.string().optional(),
})

export const ToolConfigSchema = z.object({
  polygon: z.boolean().default(true),
  rectangle: z.boolean().default(true),
  circle: z.boolean().default(false),
  marker: z.boolean().default(true),
  text: z.boolean().default(false),
  measure: z.boolean().default(true),
  editVertices: z.boolean().default(true),
  rotate: z.boolean().default(false),
  scale: z.boolean().default(false),
  defaultTool: z.string().default("polygon"),
  shortcuts: z.record(z.string(), z.string()).optional(),
})

export const SnapConfigSchema = z.object({
  vertices: z.boolean().default(true),
  edges: z.boolean().default(true),
  grid: z.boolean().default(false),
  guides: z.boolean().default(true),
  tolerance: z.number().int().min(1).max(100).default(10),
  showIndicator: z.boolean().default(true),
})

export const StyleConfigSchema = z.object({
  fillColor: z.string().regex(/^#[0-9A-Fa-f]{6}$/, "Color hex #RRGGBB requerido"),
  strokeColor: z.string().regex(/^#[0-9A-Fa-f]{6}$/, "Color hex #RRGGBB requerido").optional(),
  fillOpacity: z.number().min(0).max(1).default(0.3),
  strokeOpacity: z.number().min(0).max(1).default(1.0),
  strokeWidth: z.number().int().min(1).max(20).default(2),
  strokeStyle: LineStyleSchema.default("solid"),
  showLabel: z.boolean().default(true),
  labelColor: z.string().optional(),
  labelFontSize: z.number().int().min(8).max(32).optional(),
  icon: z.string().optional(),
})

export const GridConfigSchema = z.object({
  visible: z.boolean().default(false),
  cellSize: z.number().int().min(5).max(500).default(50),
  color: z.string().regex(/^#[0-9A-Fa-f]{6}$/).default("#E5E7EB"),
  lineWidth: z.number().int().min(1).max(10).default(1),
  forcedSnap: z.boolean().default(false),
})

export const ViewportConfigSchema = z.object({
  lat: z.number().optional(),
  lng: z.number().optional(),
  zoom: z.number().int().min(0).max(20).default(16),
  bounds: z.array(z.array(z.number())).optional(),
})

export const PlanoVisualConfigSchema = z.object({
  version: z.number().int().default(1),
  layers: z.array(LayerConfigSchema).min(1, "Debe haber al menos una capa"),
  tools: ToolConfigSchema.optional(),
  snap: SnapConfigSchema.optional(),
  stateStyles: z.record(z.string(), StyleConfigSchema).optional(),
  grid: GridConfigSchema.optional(),
  viewport: ViewportConfigSchema.optional(),
})

// ===== TYPES =====

export type LayerConfig = z.infer<typeof LayerConfigSchema>
export type ToolConfig = z.infer<typeof ToolConfigSchema>
export type SnapConfig = z.infer<typeof SnapConfigSchema>
export type StyleConfig = z.infer<typeof StyleConfigSchema>
export type GridConfig = z.infer<typeof GridConfigSchema>
export type ViewportConfig = z.infer<typeof ViewportConfigSchema>
export type PlanoVisualConfig = z.infer<typeof PlanoVisualConfigSchema>

export interface PuntoPlano {
  x: number
  y: number
}

export interface PlanoFeature {
  terrenoId?: number
  numeroLote?: string
  manzana?: string
  area?: number
  estado?: "DISPONIBLE" | "APARTADO" | "VENDIDO" | "RESERVADO" | string
  puntos: PuntoPlano[]
  tipo?: string
  fillColor: string
  strokeColor: string
  fillOpacity: number
  strokeOpacity: number
  strokeWidth: number
  showLabel: boolean
  label?: string
}

export interface PlanoRenderLayer {
  id: string
  name: string
  order: number
  visible: boolean
  locked: boolean
  features: PlanoFeature[]
}

export interface PlanoRenderData {
  layers: PlanoRenderLayer[]
}

export interface CvLotSuggestion {
  id: string
  numeroLote: string
  manzana?: string
  area?: number
  confianza: number
  puntos: PuntoPlano[]
}

// ===== DEFAULT CONFIG (Matches PlanoDefaultTemplate.java) =====

export const DEFAULT_PLANO_CONFIG: PlanoVisualConfig = {
  version: 1,
  layers: [
    { id: "imagen", name: "Imagen de fondo", type: "image", order: 0, visible: true, locked: false, opacity: 1.0, lineStyle: "solid", lineWidth: 2, showLabels: true, dataSource: "custom" },
    { id: "lotes", name: "Lotes", type: "polygon", order: 10, visible: true, locked: false, opacity: 1.0, lineStyle: "solid", lineWidth: 2, showLabels: true, dataSource: "terrenos", labelTemplate: "Lote {{numeroLote}}" },
    { id: "manzanas", name: "Manzanas", type: "polygon", order: 20, visible: true, locked: false, opacity: 1.0, lineStyle: "solid", lineWidth: 2, showLabels: true, dataSource: "custom" },
    { id: "areas_comunes", name: "Áreas comunes", type: "polygon", order: 30, visible: true, locked: false, opacity: 1.0, lineStyle: "solid", lineWidth: 2, showLabels: true, dataSource: "areas_comunes" },
    { id: "vias", name: "Vías", type: "polyline", order: 40, visible: true, locked: false, opacity: 1.0, lineStyle: "solid", lineWidth: 2, showLabels: true, dataSource: "vias" },
  ],
  tools: {
    polygon: true,
    rectangle: true,
    circle: true,
    marker: true,
    text: false,
    measure: true,
    editVertices: true,
    rotate: false,
    scale: false,
    defaultTool: "polygon",
  },
  snap: {
    vertices: true,
    edges: true,
    grid: false,
    guides: true,
    tolerance: 10,
    showIndicator: true,
  },
  stateStyles: {
    DISPONIBLE: { fillColor: "#4CAF50", strokeColor: "#4CAF50", fillOpacity: 0.3, strokeOpacity: 1.0, strokeWidth: 2, strokeStyle: "solid", showLabel: true },
    APARTADO: { fillColor: "#FFC107", strokeColor: "#FFC107", fillOpacity: 0.3, strokeOpacity: 1.0, strokeWidth: 2, strokeStyle: "solid", showLabel: true },
    VENDIDO: { fillColor: "#F44336", strokeColor: "#F44336", fillOpacity: 0.3, strokeOpacity: 1.0, strokeWidth: 2, strokeStyle: "solid", showLabel: true },
    RESERVADO: { fillColor: "#2196F3", strokeColor: "#2196F3", fillOpacity: 0.3, strokeOpacity: 1.0, strokeWidth: 2, strokeStyle: "solid", showLabel: true },
  },
  grid: {
    visible: false,
    cellSize: 50,
    color: "#E5E7EB",
    lineWidth: 1,
    forcedSnap: false,
  },
  viewport: {
    lat: 19.4326,
    lng: -99.1332,
    zoom: 16,
  },
}

export function validatePlanoConfig(config: unknown): {
  success: boolean
  data?: PlanoVisualConfig
  errors?: string[]
} {
  const result = PlanoVisualConfigSchema.safeParse(config)
  if (result.success) {
    return { success: true, data: result.data }
  }
  return {
    success: false,
    errors: result.error.issues.map((e) => `${e.path.join(".")}: ${e.message}`),
  }
}
