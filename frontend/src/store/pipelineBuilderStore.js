import { create } from 'zustand';

/**
 * Store del Pipeline Builder (Fase 1): configuración en edición con
 * historial undo/redo, flag dirty para auto-save manual y etapa seleccionada.
 */
const clone = (value) => (value == null ? value : structuredClone(value));

const usePipelineBuilderStore = create((set, get) => ({
  config: null,
  past: [],
  future: [],
  dirty: false,
  selectedStageId: null,
  isLoading: false,
  error: null,

  init: (config) => set({
    config: clone(config),
    past: [],
    future: [],
    dirty: false,
    selectedStageId: config?.stages?.[0]?.id || null,
    error: null,
  }),

  setLoading: (isLoading) => set({ isLoading }),
  setError: (error) => set({ error }),

  /** Aplica un cambio empujando el estado anterior al historial. */
  update: (mutator) => {
    const { config, past } = get();
    if (!config) return;
    const next = clone(config);
    mutator(next);
    set({
      config: next,
      past: [...past.slice(-49), clone(config)],
      future: [],
      dirty: true,
    });
  },

  setSelectedStageId: (selectedStageId) => set({ selectedStageId }),

  undo: () => {
    const { config, past, future } = get();
    if (!past.length) return;
    const previous = past[past.length - 1];
    set({
      config: previous,
      past: past.slice(0, -1),
      future: [clone(config), ...future],
      dirty: true,
    });
  },

  redo: () => {
    const { config, past, future } = get();
    if (!future.length) return;
    const [next, ...rest] = future;
    set({
      config: next,
      past: [...past, clone(config)],
      future: rest,
      dirty: true,
    });
  },

  markSaved: () => set({ dirty: false, past: [], future: [] }),
}));

export default usePipelineBuilderStore;
