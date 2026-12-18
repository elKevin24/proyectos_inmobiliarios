import { describe, it, expect } from "vitest"
import { DEFAULT_PLANO_CONFIG, validatePlanoConfig } from "../plano"
import { DEFAULT_DASHBOARD_CONFIG, validateDashboardConfig } from "../dashboard"

describe("Visual Config Schemas (Fase 3)", () => {
  it("validates DEFAULT_PLANO_CONFIG", () => {
    const res = validatePlanoConfig(DEFAULT_PLANO_CONFIG)
    expect(res.success).toBe(true)
    expect(res.data?.layers.length).toBeGreaterThanOrEqual(5)
  })

  it("rejects PlanoConfig without layers", () => {
    const res = validatePlanoConfig({ version: 1, layers: [] })
    expect(res.success).toBe(false)
    expect(res.errors?.length).toBeGreaterThan(0)
  })

  it("validates DEFAULT_DASHBOARD_CONFIG", () => {
    const res = validateDashboardConfig(DEFAULT_DASHBOARD_CONFIG)
    expect(res.success).toBe(true)
    expect(res.data?.widgets.length).toBe(7)
  })

  it("rejects DashboardConfig without widgets", () => {
    const res = validateDashboardConfig({ version: 1, widgets: [] })
    expect(res.success).toBe(false)
    expect(res.errors?.length).toBeGreaterThan(0)
  })
})
