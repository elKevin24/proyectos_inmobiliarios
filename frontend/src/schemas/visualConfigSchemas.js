import { z } from 'zod';

/**
 * Schemas Zod espejo de los DTO Java de Fase 1 (contrato OpenAPI+Zod).
 * Validan la configuración del pipeline en el frontend antes de guardar;
 * el backend revalida con Bean Validation (PipelineVisualConfig).
 */

export const actionConfigSchema = z.object({
  type: z.enum(['NOTIFY', 'CREATE_TASK', 'WEBHOOK', 'UPDATE_FIELD', 'CREATE_RECORD', 'CALL_API', 'RUN_WORKFLOW']),
  id: z.string().min(1, 'La acción necesita un id'),
  name: z.string().optional(),
  params: z.unknown().optional(),
  conditions: z.unknown().optional(),
  order: z.number().int().min(0).optional(),
  blocking: z.boolean().optional(),
  retryable: z.boolean().optional(),
  maxRetries: z.number().int().min(0).optional(),
});

export const stageConfigSchema = z.object({
  id: z.string().regex(/^[a-zA-Z][a-zA-Z0-9_-]*$/, 'El id debe ser alfanumérico, guiones o underscore'),
  name: z.string().min(1, 'Nombre obligatorio').max(50, 'Máx 50 caracteres'),
  order: z.number().int().min(0),
  color: z.string().regex(/^#[0-9A-Fa-f]{6}$/).optional().default('#6B7280'),
  icon: z.string().optional(),
  description: z.string().optional(),
  wipLimit: z.number().int().min(0).optional(),
  entryActions: z.array(actionConfigSchema).optional(),
  exitActions: z.array(actionConfigSchema).optional(),
  requiredFields: z.array(z.string()).optional(),
  isFinal: z.boolean().optional().default(false),
  isInitial: z.boolean().optional().default(false),
});

export const transitionConfigSchema = z.object({
  id: z.string().min(1, 'La transición necesita un id'),
  fromStage: z.string().min(1, 'Etapa origen obligatoria'),
  toStage: z.string().min(1, 'Etapa destino obligatoria'),
  label: z.string().optional(),
  actions: z.array(actionConfigSchema).optional(),
  requiresConfirmation: z.boolean().optional(),
  confirmationMessage: z.string().optional(),
});

export const pipelineVisualConfigSchema = z.object({
  version: z.number().int().min(1).optional().default(1),
  stages: z.array(stageConfigSchema).min(2, 'Mínimo 2 etapas requeridas'),
  transitions: z.array(transitionConfigSchema).optional().default([]),
  globalActions: z.array(actionConfigSchema).optional(),
  uiConfig: z.object({
    showCardCount: z.boolean().optional(),
    cardFields: z.array(z.string()).optional(),
    dragDropEnabled: z.boolean().optional(),
  }).passthrough().optional(),
}).superRefine((config, ctx) => {
  const ids = config.stages.map((s) => s.id.toLowerCase());
  if (new Set(ids).size !== ids.length) {
    ctx.addIssue({ code: z.ZodIssueCode.custom, message: 'Hay etapas duplicadas', path: ['stages'] });
  }
  if (!config.stages.some((s) => s.isInitial)) {
    ctx.addIssue({ code: z.ZodIssueCode.custom, message: 'Debe haber al menos una etapa inicial (isInitial=true)', path: ['stages'] });
  }
  const known = new Set(ids);
  (config.transitions || []).forEach((t, i) => {
    if (!known.has(t.fromStage.toLowerCase()) || !known.has(t.toStage.toLowerCase())) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        message: `La transición '${t.id}' referencia una etapa inexistente`,
        path: ['transitions', i],
      });
    }
  });
});

// ===== Plano (Fase 2) — espejo de PlanoVisualConfig.java =====

export const planoStyleSchema = z.object({
  fillColor: z.string().regex(/^#[0-9A-Fa-f]{6}$/).optional(),
  strokeColor: z.string().regex(/^#[0-9A-Fa-f]{6}$/).optional(),
  fillOpacity: z.number().min(0).max(1).optional(),
  strokeOpacity: z.number().min(0).max(1).optional(),
  strokeWidth: z.number().int().min(0).optional(),
  strokeStyle: z.enum(['solid', 'dashed', 'dotted']).optional(),
  showLabel: z.boolean().optional(),
}).passthrough();

export const planoLayerSchema = z.object({
  id: z.string().regex(/^[a-zA-Z][a-zA-Z0-9_-]*$/, 'El id de capa debe ser alfanumérico, guiones o underscore'),
  name: z.string().min(1, 'Nombre obligatorio').max(50),
  type: z.enum(['polygon', 'polyline', 'point', 'image', 'grid']),
  order: z.number().int().min(0).optional(),
  visible: z.boolean().optional(),
  locked: z.boolean().optional(),
  opacity: z.number().min(0).max(1).optional(),
  dataSource: z.enum(['terrenos', 'areas_comunes', 'vias', 'equipamiento', 'custom']).optional(),
  labelTemplate: z.string().optional(),
}).passthrough();

export const planoVisualConfigSchema = z.object({
  version: z.number().int().min(1).optional().default(1),
  layers: z.array(planoLayerSchema).min(1, 'El plano necesita al menos una capa'),
  tools: z.object({
    polygon: z.boolean().optional(),
    rectangle: z.boolean().optional(),
    marker: z.boolean().optional(),
    measure: z.boolean().optional(),
    text: z.boolean().optional(),
    defaultTool: z.string().optional(),
  }).passthrough().optional(),
  snap: z.object({
    vertices: z.boolean().optional(),
    edges: z.boolean().optional(),
    grid: z.boolean().optional(),
    tolerance: z.number().min(0).optional(),
    showIndicator: z.boolean().optional(),
  }).passthrough().optional(),
  stateStyles: z.record(planoStyleSchema).optional(),
  grid: z.object({
    visible: z.boolean().optional(),
    cellSize: z.number().positive().optional(),
    forcedSnap: z.boolean().optional(),
  }).passthrough().optional(),
  viewport: z.object({}).passthrough().optional(),
}).superRefine((config, ctx) => {
  const ids = config.layers.map((l) => l.id.toLowerCase());
  if (new Set(ids).size !== ids.length) {
    ctx.addIssue({ code: z.ZodIssueCode.custom, message: 'Hay capas duplicadas', path: ['layers'] });
  }
});

/** Valida sin lanzar: devuelve { success, errors[] } con mensajes legibles. */
export function validatePipelineConfig(config) {
  const result = pipelineVisualConfigSchema.safeParse(config);
  if (result.success) return { success: true, errors: [], data: result.data };
  const errors = result.error.issues.map((i) => `${i.path.join('.') || 'config'}: ${i.message}`);
  return { success: false, errors, data: null };
}

export function validatePlanoConfig(config) {
  const result = planoVisualConfigSchema.safeParse(config);
  if (result.success) return { success: true, errors: [], data: result.data };
  const errors = result.error.issues.map((i) => `${i.path.join('.') || 'config'}: ${i.message}`);
  return { success: false, errors, data: null };
}
