import api from './api';

/**
 * Cliente REST de configuraciones visuales (Fase 0/1 Visual-First).
 * Contrato: GET/POST /visual-config/pipeline/default y
 * POST /visual-config/pipeline/execute (ver VISUAL_FIRST_PLAN.md).
 */
const visualConfigService = {
  // Pipeline "default" del tenant (se crea con la plantilla si no existe)
  getPipelineDefault: async () => {
    const response = await api.get('/visual-config/pipeline/default');
    return response.data;
  },

  // Extrae el objeto pipeline desde el DTO (configJson puede venir objeto o string)
  extractPipelineConfig: (dto) => {
    if (!dto) return null;
    const raw = dto.configJson ?? dto.config ?? dto;
    if (typeof raw === 'string') {
      try { return JSON.parse(raw); } catch { return null; }
    }
    return raw;
  },

  // Guarda una nueva versión del pipeline default (upsert genérico del backend)
  savePipelineDefault: async (pipelineConfig) => {
    const response = await api.post('/visual-config', {
      configType: 'PIPELINE',
      configKey: 'default',
      configJson: pipelineConfig,
      description: 'Pipeline comercial (Kanban de terrenos)',
    });
    return response.data;
  },

  // Config visual del plano de un proyecto (Fase 2): la crea con plantilla si no existe
  getPlanoConfig: async (proyectoId) => {
    const response = await api.get(`/visual-config/plano/proyecto/${proyectoId}`);
    return response.data;
  },

  // Guarda una nueva versión de la config del plano del proyecto
  savePlanoConfig: async (proyectoId, planoConfig) => {
    const response = await api.post(`/visual-config/plano/proyecto/${proyectoId}`, planoConfig);
    return response.data;
  },

  // Fase 3: Dashboard Builder & Engine
  getDashboardDefault: async () => {
    const response = await api.get('/visual-config/dashboard/default');
    return response.data;
  },

  saveDashboardConfig: async (configKey, dashboardConfig) => {
    const response = await api.post(`/visual-config/dashboard/${encodeURIComponent(configKey)}`, dashboardConfig);
    return response.data;
  },

  resolveDashboard: async (configKey = 'default') => {
    const response = await api.post(`/visual-config/dashboard/${encodeURIComponent(configKey)}/resolve`);
    return response.data;
  },

  resolveDashboardPreview: async (dashboardConfig) => {
    const response = await api.post('/visual-config/dashboard/resolve-preview', dashboardConfig);
    return response.data;
  },

  listDashboardMetrics: async () => {
    const response = await api.get('/visual-config/dashboard/metrics');
    return Array.isArray(response.data) ? response.data : [];
  },

  // Ejecuta una transición del pipeline (Kanban drag & drop)
  executeTransition: async ({ entityType, entityId, fromStage, toStage, configKey = 'default', context = {} }) => {
    const response = await api.post('/visual-config/pipeline/execute', {
      entityType,
      entityId,
      fromStage,
      toStage,
      configKey,
      context,
    });
    return response.data;
  },

  // CRUD genérico
  listConfigs: async (tipo) => {
    const response = await api.get('/visual-config', { params: tipo ? { tipo } : {} });
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },

  getConfig: async (type, key) => {
    const response = await api.get(`/visual-config/${type}/${key}`);
    return response.data;
  },
};

/**
 * Normaliza el resultado de una transición (el backend puede devolver
 * executedActions con {type,status,detail} o {actionType,success,result}).
 */
export const normalizeTransitionResult = (raw) => {
  if (!raw || typeof raw !== 'object') {
    return { success: false, errors: ['Respuesta vacía del servidor'], executedActions: [], warnings: [] };
  }
  const executedActions = (raw.executedActions || []).map((a) => ({
    actionId: a.actionId || a.id || '?',
    type: a.type || a.actionType || a.action_type || '?',
    status: a.status || (a.success === false ? 'FAILED' : 'SUCCESS'),
    detail: a.detail || a.result || a.error || '',
  }));
  const errors = Array.isArray(raw.errors) ? raw.errors : (raw.error ? [raw.error] : []);
  const warnings = Array.isArray(raw.warnings) ? raw.warnings : [];
  return {
    success: raw.success !== false && errors.length === 0,
    newStage: raw.newStage || raw.toStage || null,
    executedActions,
    errors,
    warnings,
  };
};

export default visualConfigService;
