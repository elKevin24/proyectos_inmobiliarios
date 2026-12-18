import { z } from "zod"

// ===== BASE SCHEMAS =====

export const ActionConfigSchema = z.object({
  type: z.enum(["NOTIFY", "CREATE_TASK", "WEBHOOK", "UPDATE_FIELD", "CREATE_RECORD", "CALL_API", "RUN_WORKFLOW"]),
  id: z.string().min(1, "ID es obligatorio"),
  name: z.string().optional(),
  params: z.record(z.string(), z.unknown()).optional(),
  conditions: z.unknown().optional(),
  order: z.number().default(0),
  blocking: z.boolean().default(true),
  retryable: z.boolean().default(false),
  maxRetries: z.number().default(3),
})

export const RuleConfigSchema = z.object({
  id: z.string().min(1, "ID es obligatorio"),
  description: z.string().optional(),
  expression: z.unknown().refine((val) => val !== undefined && val !== null, "Expresión JSONLogic es obligatoria"),
  errorMessage: z.string().optional(),
  severity: z.enum(["ERROR", "WARNING", "INFO"]).default("ERROR"),
})

export const StageConfigSchema = z.object({
  id: z.string().regex(/^[a-zA-Z][a-zA-Z0-9_-]*$/, "ID debe ser alfanumérico, guiones o underscore, sin espacios"),
  name: z.string().min(1, "Nombre es obligatorio").max(50, "Nombre máx 50 caracteres"),
  order: z.number().min(0, "Orden mínimo 0"),
  color: z.string().regex(/^#[0-9A-Fa-f]{6}$/, "Color debe ser hexadecimal #RRGGBB").default("#6B7280"),
  icon: z.string().optional(),
  description: z.string().optional(),
  wipLimit: z.number().min(0).optional(),
  entryActions: z.array(ActionConfigSchema).optional(),
  exitActions: z.array(ActionConfigSchema).optional(),
  entryRules: z.array(RuleConfigSchema).optional(),
  exitRules: z.array(RuleConfigSchema).optional(),
  requiredFields: z.array(z.string()).optional(),
  isFinal: z.boolean().default(false),
  isInitial: z.boolean().default(false),
})

export const TransitionConfigSchema = z.object({
  id: z.string().min(1, "ID es obligatorio"),
  fromStage: z.string().min(1, "Stage origen es obligatorio"),
  toStage: z.string().min(1, "Stage destino es obligatorio"),
  label: z.string().optional(),
  icon: z.string().optional(),
  actions: z.array(ActionConfigSchema).optional(),
  conditions: z.array(RuleConfigSchema).optional(),
  requiresConfirmation: z.boolean().default(false),
  confirmationMessage: z.string().optional(),
  style: z.enum(["solid", "dashed", "dotted"]).default("solid"),
})

export const KanbanUiConfigSchema = z.object({
  showCardCount: z.boolean().default(true),
  showAssignee: z.boolean().default(true),
  cardFields: z.array(z.string()).optional(),
  detailFields: z.array(z.string()).optional(),
  groupBy: z.string().optional(),
  dragDropEnabled: z.boolean().default(true),
  autoScroll: z.boolean().default(true),
  animations: z.boolean().default(true),
  theme: z.enum(["default", "dark", "high-contrast"]).default("default"),
})

export const PipelineVisualConfigSchema = z.object({
  version: z.number().default(1),
  stages: z.array(StageConfigSchema).min(2, "Mínimo 2 etapas requeridas"),
  transitions: z.array(TransitionConfigSchema),
  globalActions: z.array(ActionConfigSchema).optional(),
  uiConfig: KanbanUiConfigSchema.optional(),
  globalRules: z.unknown().optional(),
})

// ===== TYPES =====

export type ActionConfig = z.infer<typeof ActionConfigSchema>
export type RuleConfig = z.infer<typeof RuleConfigSchema>
export type StageConfig = z.infer<typeof StageConfigSchema>
export type TransitionConfig = z.infer<typeof TransitionConfigSchema>
export type KanbanUiConfig = z.infer<typeof KanbanUiConfigSchema>
export type PipelineVisualConfig = z.infer<typeof PipelineVisualConfigSchema>

// ===== VALIDATION HELPERS =====

export function validatePipelineConfig(config: unknown): { success: boolean; data?: PipelineVisualConfig; errors?: string[] } {
  const result = PipelineVisualConfigSchema.safeParse(config)
  if (result.success) {
    return { success: true, data: result.data }
  }
  const zodError = result.error as any
  return { success: false, errors: zodError.issues.map((e: any) => `${e.path.join(".")}: ${e.message}`) }
}

export function validateStageConfig(stage: unknown): { success: boolean; data?: StageConfig; errors?: string[] } {
  const result = StageConfigSchema.safeParse(stage)
  if (result.success) {
    return { success: true, data: result.data }
  }
  const zodError = result.error as any
  return { success: false, errors: zodError.issues.map((e: any) => `${e.path.join(".")}: ${e.message}`) }
}

export function validateTransitionConfig(transition: unknown): { success: boolean; data?: TransitionConfig; errors?: string[] } {
  const result = TransitionConfigSchema.safeParse(transition)
  if (result.success) {
    return { success: true, data: result.data }
  }
  const zodError = result.error as any
  return { success: false, errors: zodError.issues.map((e: any) => `${e.path.join(".")}: ${e.message}`) }
}

// ===== DEFAULT CONFIG =====

export const DEFAULT_PIPELINE_CONFIG: PipelineVisualConfig = {
  version: 1,
  stages: [
    {
      id: "cotizacion",
      name: "Cotización",
      order: 0,
      color: "#3B82F6",
      icon: "file-text",
      isInitial: true,
      isFinal: false,
      entryActions: [],
      exitActions: [],
      entryRules: [],
      exitRules: [],
    },
    {
      id: "apartado",
      name: "Apartado",
      order: 1,
      color: "#F59E0B",
      icon: "calendar-clock",
      isInitial: false,
      isFinal: false,
      entryActions: [],
      exitActions: [],
      entryRules: [],
      exitRules: [],
    },
    {
      id: "venta",
      name: "Venta",
      order: 2,
      color: "#22C55E",
      icon: "check-circle",
      isInitial: false,
      isFinal: true,
      entryActions: [],
      exitActions: [],
      entryRules: [],
      exitRules: [],
    },
  ],
  transitions: [
    {
      id: "c-a",
      fromStage: "cotizacion",
      toStage: "apartado",
      label: "Apartar",
      requiresConfirmation: false,
      style: "solid",
      actions: [],
      conditions: [],
    },
    {
      id: "a-v",
      fromStage: "apartado",
      toStage: "venta",
      label: "Vender",
      requiresConfirmation: false,
      style: "solid",
      actions: [],
      conditions: [],
    },
  ],
  globalActions: [],
  uiConfig: {
    showCardCount: true,
    showAssignee: true,
    dragDropEnabled: true,
    autoScroll: true,
    animations: true,
    theme: "default",
  },
  globalRules: {},
}