import { create } from "zustand"
import { persist } from "zustand/middleware"
import {
  DEFAULT_PLANO_CONFIG,
  type CvLotSuggestion,
  type GridConfig,
  type LayerConfig,
  type PlanoFeature,
  type PlanoVisualConfig,
  type SnapConfig,
  type StyleConfig,
  type ToolConfig,
} from "@/types/visual-config/plano"

interface PlanoHistoryEntry {
  config: PlanoVisualConfig
  drawnFeatures: Record<string, PlanoFeature[]>
  timestamp: number
}

interface PlanoEditorState {
  proyectoId: number | null
  config: PlanoVisualConfig
  drawnFeatures: Record<string, PlanoFeature[]>
  cvSuggestions: CvLotSuggestion[]
  selectedLayerId: string | null
  selectedFeatureIds: string[]
  activeTool: string
  history: PlanoHistoryEntry[]
  historyIndex: number
  isDirty: boolean

  setProyectoId: (proyectoId: number | null) => void
  setConfig: (config: PlanoVisualConfig) => void
  loadConfig: (config: PlanoVisualConfig, proyectoId?: number) => void
  setSelectedLayerId: (layerId: string | null) => void
  setSelectedFeatureIds: (ids: string[]) => void
  toggleFeatureSelection: (id: string) => void
  setActiveTool: (tool: string) => void

  // Layer operations
  updateLayer: (layerId: string, patch: Partial<LayerConfig>) => void
  toggleLayerVisibility: (layerId: string) => void
  toggleLayerLock: (layerId: string) => void
  addLayer: (layer: LayerConfig) => void
  reorderLayers: (fromIndex: number, toIndex: number) => void

  // Style & tool operations
  updateStateStyle: (estado: string, patch: Partial<StyleConfig>) => void
  updateSnap: (patch: Partial<SnapConfig>) => void
  updateGrid: (patch: Partial<GridConfig>) => void
  updateTools: (patch: Partial<ToolConfig>) => void

  // Features & CV suggestions
  addFeatureToLayer: (layerId: string, feature: PlanoFeature) => void
  setLayerFeatures: (layerId: string, features: PlanoFeature[]) => void
  setCvSuggestions: (suggestions: CvLotSuggestion[]) => void
  acceptCvSuggestion: (suggestionId: string, targetLayerId?: string) => void
  dismissCvSuggestion: (suggestionId: string) => void

  // History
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

export const usePlanoEditorStore = create<PlanoEditorState>()(
  persist(
    (set, get) => ({
      proyectoId: null,
      config: DEFAULT_PLANO_CONFIG,
      drawnFeatures: {},
      cvSuggestions: [],
      selectedLayerId: "lotes",
      selectedFeatureIds: [],
      activeTool: "polygon",
      history: [{ config: DEFAULT_PLANO_CONFIG, drawnFeatures: {}, timestamp: Date.now() }],
      historyIndex: 0,
      isDirty: false,

      setProyectoId: (proyectoId) => set({ proyectoId }),

      setConfig: (config) => set({ config, isDirty: true }),

      loadConfig: (config, proyectoId) =>
        set({
          proyectoId: proyectoId ?? get().proyectoId,
          config,
          history: [{ config: clone(config), drawnFeatures: clone(get().drawnFeatures), timestamp: Date.now() }],
          historyIndex: 0,
          isDirty: false,
          selectedLayerId: config.layers[0]?.id ?? null,
        }),

      setSelectedLayerId: (selectedLayerId) => set({ selectedLayerId }),

      setSelectedFeatureIds: (selectedFeatureIds) => set({ selectedFeatureIds }),

      toggleFeatureSelection: (id) =>
        set((state) => ({
          selectedFeatureIds: state.selectedFeatureIds.includes(id)
            ? state.selectedFeatureIds.filter((fid) => fid !== id)
            : [...state.selectedFeatureIds, id],
        })),

      setActiveTool: (activeTool) => set({ activeTool }),

      updateLayer: (layerId, patch) => {
        const next = {
          ...get().config,
          layers: get().config.layers.map((l) => (l.id === layerId ? { ...l, ...patch } : l)),
        }
        set({ config: next, isDirty: true })
        get().pushHistory()
      },

      toggleLayerVisibility: (layerId) => {
        const layer = get().config.layers.find((l) => l.id === layerId)
        if (!layer) return
        get().updateLayer(layerId, { visible: !layer.visible })
      },

      toggleLayerLock: (layerId) => {
        const layer = get().config.layers.find((l) => l.id === layerId)
        if (!layer) return
        get().updateLayer(layerId, { locked: !layer.locked })
      },

      addLayer: (layer) => {
        const next = {
          ...get().config,
          layers: [...get().config.layers, layer],
        }
        set({ config: next, selectedLayerId: layer.id, isDirty: true })
        get().pushHistory()
      },

      reorderLayers: (fromIndex, toIndex) => {
        const layers = [...get().config.layers]
        const [moved] = layers.splice(fromIndex, 1)
        if (!moved) return
        layers.splice(toIndex, 0, moved)
        const reordered = layers.map((l, idx) => ({ ...l, order: idx * 10 }))
        set({ config: { ...get().config, layers: reordered }, isDirty: true })
        get().pushHistory()
      },

      updateStateStyle: (estado, patch) => {
        const currentStyles = get().config.stateStyles ?? {}
        const existing = currentStyles[estado] ?? {
          fillColor: "#4CAF50",
          strokeColor: "#4CAF50",
          fillOpacity: 0.3,
          strokeOpacity: 1.0,
          strokeWidth: 2,
          strokeStyle: "solid" as const,
          showLabel: true,
        }
        const next: PlanoVisualConfig = {
          ...get().config,
          stateStyles: {
            ...currentStyles,
            [estado]: { ...existing, ...patch },
          },
        }
        set({ config: next, isDirty: true })
        get().pushHistory()
      },

      updateSnap: (patch) => {
        const next: PlanoVisualConfig = {
          ...get().config,
          snap: { ...(get().config.snap ?? DEFAULT_PLANO_CONFIG.snap!), ...patch },
        }
        set({ config: next, isDirty: true })
      },

      updateGrid: (patch) => {
        const next: PlanoVisualConfig = {
          ...get().config,
          grid: { ...(get().config.grid ?? DEFAULT_PLANO_CONFIG.grid!), ...patch },
        }
        set({ config: next, isDirty: true })
      },

      updateTools: (patch) => {
        const next: PlanoVisualConfig = {
          ...get().config,
          tools: { ...(get().config.tools ?? DEFAULT_PLANO_CONFIG.tools!), ...patch },
        }
        set({ config: next, isDirty: true })
      },

      addFeatureToLayer: (layerId, feature) => {
        const current = get().drawnFeatures[layerId] ?? []
        set({
          drawnFeatures: {
            ...get().drawnFeatures,
            [layerId]: [...current, feature],
          },
          isDirty: true,
        })
        get().pushHistory()
      },

      setLayerFeatures: (layerId, features) => {
        set({
          drawnFeatures: {
            ...get().drawnFeatures,
            [layerId]: features,
          },
          isDirty: true,
        })
      },

      setCvSuggestions: (cvSuggestions) => set({ cvSuggestions }),

      acceptCvSuggestion: (suggestionId, targetLayerId = "lotes") => {
        const suggestion = get().cvSuggestions.find((s) => s.id === suggestionId)
        if (!suggestion) return
        const style = get().config.stateStyles?.DISPONIBLE
        const newFeature: PlanoFeature = {
          numeroLote: suggestion.numeroLote,
          manzana: suggestion.manzana,
          area: suggestion.area,
          estado: "DISPONIBLE",
          puntos: suggestion.puntos,
          tipo: "polygon",
          fillColor: style?.fillColor ?? "#4CAF50",
          strokeColor: style?.strokeColor ?? "#4CAF50",
          fillOpacity: style?.fillOpacity ?? 0.3,
          strokeOpacity: style?.strokeOpacity ?? 1.0,
          strokeWidth: style?.strokeWidth ?? 2,
          showLabel: style?.showLabel ?? true,
          label: `Lote ${suggestion.numeroLote}`,
        }
        get().addFeatureToLayer(targetLayerId, newFeature)
        set((state) => ({
          cvSuggestions: state.cvSuggestions.filter((s) => s.id !== suggestionId),
        }))
      },

      dismissCvSuggestion: (suggestionId) =>
        set((state) => ({
          cvSuggestions: state.cvSuggestions.filter((s) => s.id !== suggestionId),
        })),

      pushHistory: () => {
        const { config, drawnFeatures, history, historyIndex } = get()
        const entry: PlanoHistoryEntry = {
          config: clone(config),
          drawnFeatures: clone(drawnFeatures),
          timestamp: Date.now(),
        }
        const nextHistory = history.slice(0, historyIndex + 1)
        nextHistory.push(entry)
        if (nextHistory.length > MAX_HISTORY) nextHistory.shift()
        set({ history: nextHistory, historyIndex: nextHistory.length - 1 })
      },

      undo: () => {
        const { history, historyIndex } = get()
        if (historyIndex > 0) {
          const prevIndex = historyIndex - 1
          const entry = history[prevIndex]
          set({
            config: clone(entry.config),
            drawnFeatures: clone(entry.drawnFeatures),
            historyIndex: prevIndex,
            isDirty: true,
          })
        }
      },

      redo: () => {
        const { history, historyIndex } = get()
        if (historyIndex < history.length - 1) {
          const nextIndex = historyIndex + 1
          const entry = history[nextIndex]
          set({
            config: clone(entry.config),
            drawnFeatures: clone(entry.drawnFeatures),
            historyIndex: nextIndex,
            isDirty: true,
          })
        }
      },

      canUndo: () => get().historyIndex > 0,
      canRedo: () => get().historyIndex < get().history.length - 1,
      markClean: () => set({ isDirty: false }),
      reset: () =>
        set({
          config: DEFAULT_PLANO_CONFIG,
          drawnFeatures: {},
          cvSuggestions: [],
          selectedLayerId: "lotes",
          selectedFeatureIds: [],
          history: [{ config: DEFAULT_PLANO_CONFIG, drawnFeatures: {}, timestamp: Date.now() }],
          historyIndex: 0,
          isDirty: false,
        }),
    }),
    {
      name: "plano-editor-storage",
      partialize: (state) => ({
        proyectoId: state.proyectoId,
        config: state.config,
        drawnFeatures: state.drawnFeatures,
      }),
    }
  )
)
