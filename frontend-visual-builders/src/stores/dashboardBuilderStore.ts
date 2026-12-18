import { create } from "zustand"
import { persist } from "zustand/middleware"
import {
  DEFAULT_DASHBOARD_CONFIG,
  type DashboardVisualConfig,
  type ResolvedWidgetData,
  type WidgetConfig,
  type WidgetPosition,
} from "@/types/visual-config/dashboard"

interface DashboardHistoryEntry {
  config: DashboardVisualConfig
  timestamp: number
}

interface DashboardBuilderState {
  configKey: string
  config: DashboardVisualConfig
  resolvedWidgets: Record<string, ResolvedWidgetData>
  selectedWidgetId: string | null
  history: DashboardHistoryEntry[]
  historyIndex: number
  isDirty: boolean

  setConfigKey: (key: string) => void
  setConfig: (config: DashboardVisualConfig) => void
  loadConfig: (config: DashboardVisualConfig, configKey?: string) => void
  setResolvedWidgets: (widgets: ResolvedWidgetData[]) => void
  setSelectedWidgetId: (id: string | null) => void

  addWidget: (widget: WidgetConfig) => void
  updateWidget: (id: string, patch: Partial<WidgetConfig>) => void
  updateWidgetPosition: (id: string, pos: Partial<WidgetPosition>) => void
  removeWidget: (id: string) => void

  pushHistory: () => void
  undo: () => void
  redo: () => void
  canUndo: () => boolean
  canRedo: () => boolean
  markClean: () => void
  reset: () => void
}

const MAX_HISTORY = 50
const clone = <T,>(v: T): T => JSON.parse(JSON.stringify(v))

export const useDashboardBuilderStore = create<DashboardBuilderState>()(
  persist(
    (set, get) => ({
      configKey: "default",
      config: DEFAULT_DASHBOARD_CONFIG,
      resolvedWidgets: {},
      selectedWidgetId: null,
      history: [{ config: DEFAULT_DASHBOARD_CONFIG, timestamp: Date.now() }],
      historyIndex: 0,
      isDirty: false,

      setConfigKey: (configKey) => set({ configKey }),

      setConfig: (config) => set({ config, isDirty: true }),

      loadConfig: (config, configKey) =>
        set({
          configKey: configKey ?? get().configKey,
          config,
          history: [{ config: clone(config), timestamp: Date.now() }],
          historyIndex: 0,
          isDirty: false,
          selectedWidgetId: null,
        }),

      setResolvedWidgets: (widgets) => {
        const map: Record<string, ResolvedWidgetData> = {}
        for (const w of widgets) {
          map[w.widgetId] = w
        }
        set({ resolvedWidgets: map })
      },

      setSelectedWidgetId: (selectedWidgetId) => set({ selectedWidgetId }),

      addWidget: (widget) => {
        const next: DashboardVisualConfig = {
          ...get().config,
          widgets: [...get().config.widgets, widget],
        }
        set({ config: next, selectedWidgetId: widget.id, isDirty: true })
        get().pushHistory()
      },

      updateWidget: (id, patch) => {
        const next: DashboardVisualConfig = {
          ...get().config,
          widgets: get().config.widgets.map((w) => (w.id === id ? { ...w, ...patch } : w)),
        }
        set({ config: next, isDirty: true })
        get().pushHistory()
      },

      updateWidgetPosition: (id, pos) => {
        const next: DashboardVisualConfig = {
          ...get().config,
          widgets: get().config.widgets.map((w) =>
            w.id === id
              ? {
                  ...w,
                  position: {
                    x: pos.x ?? w.position?.x ?? 0,
                    y: pos.y ?? w.position?.y ?? 0,
                    w: pos.w ?? w.position?.w ?? 4,
                    h: pos.h ?? w.position?.h ?? 3,
                    minW: w.position?.minW ?? 2,
                    minH: w.position?.minH ?? 2,
                  },
                }
              : w
          ),
        }
        set({ config: next, isDirty: true })
      },

      removeWidget: (id) => {
        if (get().config.widgets.length <= 1) return
        const next: DashboardVisualConfig = {
          ...get().config,
          widgets: get().config.widgets.filter((w) => w.id !== id),
        }
        set({
          config: next,
          selectedWidgetId: get().selectedWidgetId === id ? null : get().selectedWidgetId,
          isDirty: true,
        })
        get().pushHistory()
      },

      pushHistory: () => {
        const { config, history, historyIndex } = get()
        const entry: DashboardHistoryEntry = { config: clone(config), timestamp: Date.now() }
        const nextHistory = history.slice(0, historyIndex + 1)
        nextHistory.push(entry)
        if (nextHistory.length > MAX_HISTORY) nextHistory.shift()
        set({ history: nextHistory, historyIndex: nextHistory.length - 1 })
      },

      undo: () => {
        const { history, historyIndex } = get()
        if (historyIndex > 0) {
          const prevIndex = historyIndex - 1
          set({ config: clone(history[prevIndex].config), historyIndex: prevIndex, isDirty: true })
        }
      },

      redo: () => {
        const { history, historyIndex } = get()
        if (historyIndex < history.length - 1) {
          const nextIndex = historyIndex + 1
          set({ config: clone(history[nextIndex].config), historyIndex: nextIndex, isDirty: true })
        }
      },

      canUndo: () => get().historyIndex > 0,
      canRedo: () => get().historyIndex < get().history.length - 1,
      markClean: () => set({ isDirty: false }),
      reset: () =>
        set({
          config: DEFAULT_DASHBOARD_CONFIG,
          selectedWidgetId: null,
          history: [{ config: DEFAULT_DASHBOARD_CONFIG, timestamp: Date.now() }],
          historyIndex: 0,
          isDirty: false,
        }),
    }),
    {
      name: "dashboard-builder-storage",
      partialize: (state) => ({
        configKey: state.configKey,
        config: state.config,
      }),
    }
  )
)
