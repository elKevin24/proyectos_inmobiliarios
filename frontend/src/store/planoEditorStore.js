import { create } from 'zustand';

/**
 * Store del Plano Editor (Fase 2): configuración visual del plano con
 * historial undo/redo (mismo patrón que pipelineBuilderStore).
 * Los borradores dibujados viven en el componente; aquí solo la config.
 */
const clone = (value) => (value == null ? value : structuredClone(value));

const usePlanoEditorStore = create((set, get) => ({
  config: null,
  past: [],
  future: [],
  dirty: false,
  isLoading: false,
  error: null,

  init: (config) => set({
    config: clone(config),
    past: [],
    future: [],
    dirty: false,
    error: null,
  }),

  setLoading: (isLoading) => set({ isLoading }),
  setError: (error) => set({ error }),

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

export default usePlanoEditorStore;
