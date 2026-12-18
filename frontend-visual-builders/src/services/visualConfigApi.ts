import type { PlanoVisualConfig } from "@/types/visual-config/plano"
import type {
  DashboardResolveResponse,
  DashboardVisualConfig,
  MetricDefinition,
} from "@/types/visual-config/dashboard"

export interface VisualConfigDto<T = unknown> {
  id?: number
  configType: "PIPELINE" | "PLANO" | "DASHBOARD" | "FORM" | "WORKFLOW"
  configKey: string
  configJson: T
  version?: number
  active?: boolean
  description?: string
}

const API_BASE = "/api/v1/visual-config"

function getAuthHeaders(): Record<string, string> {
  const token = typeof window !== "undefined" ? localStorage.getItem("accessToken") : null
  return {
    "Content-Type": "application/json",
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  }
}

async function requestJson<T>(url: string, options?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    ...options,
    headers: {
      ...getAuthHeaders(),
      ...(options?.headers ?? {}),
    },
  })
  if (!response.ok) {
    const errorText = await response.text().catch(() => response.statusText)
    throw new Error(`API error (${response.status}): ${errorText}`)
  }
  return response.json() as Promise<T>
}

export const visualConfigApi = {
  // ===== PLANO =====
  getPlanoConfig(proyectoId: number): Promise<VisualConfigDto<PlanoVisualConfig>> {
    return requestJson<VisualConfigDto<PlanoVisualConfig>>(`${API_BASE}/plano/proyecto/${proyectoId}`)
  },

  savePlanoConfig(proyectoId: number, config: PlanoVisualConfig): Promise<VisualConfigDto<PlanoVisualConfig>> {
    return requestJson<VisualConfigDto<PlanoVisualConfig>>(`${API_BASE}/plano/proyecto/${proyectoId}`, {
      method: "POST",
      body: JSON.stringify(config),
    })
  },

  // ===== DASHBOARD =====
  getDashboardDefault(): Promise<VisualConfigDto<DashboardVisualConfig>> {
    return requestJson<VisualConfigDto<DashboardVisualConfig>>(`${API_BASE}/dashboard/default`)
  },

  saveDashboardConfig(
    configKey: string,
    config: DashboardVisualConfig
  ): Promise<VisualConfigDto<DashboardVisualConfig>> {
    return requestJson<VisualConfigDto<DashboardVisualConfig>>(
      `${API_BASE}/dashboard/${encodeURIComponent(configKey)}`,
      {
        method: "POST",
        body: JSON.stringify(config),
      }
    )
  },

  resolveDashboard(configKey = "default"): Promise<DashboardResolveResponse> {
    return requestJson<DashboardResolveResponse>(
      `${API_BASE}/dashboard/${encodeURIComponent(configKey)}/resolve`,
      { method: "POST" }
    )
  },

  resolveDashboardPreview(config: DashboardVisualConfig): Promise<DashboardResolveResponse> {
    return requestJson<DashboardResolveResponse>(`${API_BASE}/dashboard/resolve-preview`, {
      method: "POST",
      body: JSON.stringify(config),
    })
  },

  listDashboardMetrics(): Promise<MetricDefinition[]> {
    return requestJson<MetricDefinition[]>(`${API_BASE}/dashboard/metrics`)
  },
}
