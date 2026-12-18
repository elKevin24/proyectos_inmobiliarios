import { create } from "zustand"
import { persist } from "zustand/middleware"
import type { PipelineVisualConfig, StageConfig, TransitionConfig, ActionConfig } from "@/types/visual-config/pipeline"
import { DEFAULT_PIPELINE_CONFIG } from "@/types/visual-config/pipeline"

interface HistoryEntry {
  config: PipelineVisualConfig
  timestamp: number
}

interface PipelineBuilderState {
  // Config
  config: PipelineVisualConfig
  setConfig: (config: PipelineVisualConfig) => void

  // Selection
  selectedNodeId: string | null
  setSelectedNodeId: (id: string | null) => void

  // History for undo/redo
  history: HistoryEntry[]
  historyIndex: number
  pushHistory: () => void
  undo: () => void
  redo: () => void
  canUndo: boolean
  canRedo: boolean

  // Dirty tracking
  isDirty: boolean
  markDirty: () => void
  markClean: () => void

  // Load/Save
  loadConfig: (config: PipelineVisualConfig) => void
  reset: () => void
}

const MAX_HISTORY = 50

export const usePipelineBuilderStore = create<PipelineBuilderState>()(
  persist(
    (set, get) => ({
      // Initial state
      config: DEFAULT_PIPELINE_CONFIG,
      selectedNodeId: null,
      history: [{ config: DEFAULT_PIPELINE_CONFIG, timestamp: Date.now() }],
      historyIndex: 0,
      isDirty: false,

      // Config
      setConfig: (config) => set({ config, isDirty: true }),

      // Selection
      setSelectedNodeId: (id) => set({ selectedNodeId: id }),

      // History
      pushHistory: () => {
        const { config, history, historyIndex } = get()
        const newEntry = { config: JSON.parse(JSON.stringify(config)), timestamp: Date.now() }
        const newHistory = history.slice(0, historyIndex + 1)
        newHistory.push(newEntry)
        if (newHistory.length > MAX_HISTORY) newHistory.shift()
        set({ history: newHistory, historyIndex: newHistory.length - 1, isDirty: true })
      },

      undo: () => {
        const { history, historyIndex, setConfig } = get()
        if (historyIndex > 0) {
          const newIndex = historyIndex - 1
          setConfig(history[newIndex].config)
          set({ historyIndex: newIndex })
        }
      },

      redo: () => {
        const { history, historyIndex, setConfig } = get()
        if (historyIndex < history.length - 1) {
          const newIndex = historyIndex + 1
          setConfig(history[newIndex].config)
          set({ historyIndex: newIndex })
        }
      },

      get canUndo() {
        return get().historyIndex > 0
      },

      get canRedo() {
        const { history, historyIndex } = get()
        return historyIndex < history.length - 1
      },

      // Dirty tracking
      markDirty: () => set({ isDirty: true }),
      markClean: () => set({ isDirty: false }),

      // Load/Save
      loadConfig: (config) => set({
        config,
        history: [{ config: JSON.parse(JSON.stringify(config)), timestamp: Date.now() }],
        historyIndex: 0,
        isDirty: false,
      }),

      reset: () => set({
        config: DEFAULT_PIPELINE_CONFIG,
        selectedNodeId: null,
        history: [{ config: DEFAULT_PIPELINE_CONFIG, timestamp: Date.now() }],
        historyIndex: 0,
        isDirty: false,
      }),
    }),
    {
      name: "pipeline-builder-storage",
      partialize: (state) => ({
        config: state.config,
      }),
    }
  )
)