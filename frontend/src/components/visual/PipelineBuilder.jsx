import { useMemo, useState, useCallback } from 'react';
import {
  ReactFlow, Background, Controls,
} from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import usePipelineBuilderStore from '../../store/pipelineBuilderStore';
import './visual.css';

const layoutNodes = (stages) =>
  [...stages].sort((a, b) => (a.order ?? 0) - (b.order ?? 0)).map((stage, i) => ({
    id: stage.id,
    position: { x: i * 290, y: 80 },
    data: { label: `${stage.name}` },
    style: {
      borderTop: `5px solid ${stage.color || '#6B7280'}`,
      borderRadius: 10,
      padding: '6px 10px',
      minWidth: 150,
      textAlign: 'center',
      fontWeight: 600,
      background: '#fff',
      color: '#111827',
    },
  }));

const buildEdges = (transitions) =>
  (transitions || []).map((t) => ({
    id: t.id,
    source: t.fromStage,
    target: t.toStage,
    label: t.label || '',
    animated: false,
  }));

/**
 * Pipeline Builder visual (Fase 1): nodos = etapas, flechas = transiciones.
 * Las posiciones del canvas son locales (el contrato persistido no lleva
 * x/y por etapa); se edita nombre/color/orden/WIP y la lista de transiciones.
 */
const PipelineBuilder = () => {
  const config = usePipelineBuilderStore((s) => s.config);
  const update = usePipelineBuilderStore((s) => s.update);
  const selectedStageId = usePipelineBuilderStore((s) => s.selectedStageId);
  const setSelectedStageId = usePipelineBuilderStore((s) => s.setSelectedStageId);

  const [positions, setPositions] = useState({}); // id -> {x,y} tras arrastrar en el canvas

  const nodes = useMemo(() => {
    if (!config?.stages) return [];
    return layoutNodes(config.stages).map((n) => ({
      ...n,
      position: positions[n.id] || n.position,
      selected: n.id === selectedStageId,
    }));
  }, [config, positions, selectedStageId]);

  const edges = useMemo(() => buildEdges(config?.transitions), [config]);

  const onNodesChange = useCallback((changes) => {
    // Solo registramos posiciones locales; la estructura vive en el store.
    setPositions((prev) => {
      const next = { ...prev };
      changes.forEach((c) => {
        if (c.type === 'position' && c.position) next[c.id] = c.position;
      });
      return next;
    });
    const selected = changes.find((c) => c.type === 'select' && c.selected);
    if (selected) setSelectedStageId(selected.id);
  }, [setSelectedStageId]);

  const onConnect = useCallback((connection) => {
    if (!connection.source || !connection.target || connection.source === connection.target) return;
    update((draft) => {
      draft.transitions = draft.transitions || [];
      const exists = draft.transitions.some(
        (t) => t.fromStage === connection.source && t.toStage === connection.target,
      );
      if (!exists) {
        draft.transitions.push({
          id: `${connection.source.toLowerCase()}-a-${connection.target.toLowerCase()}`,
          fromStage: connection.source,
          toStage: connection.target,
          label: '',
          actions: [],
        });
      }
    });
  }, [update]);

  const stage = config?.stages?.find((s) => s.id === selectedStageId) || null;

  const patchStage = (patch) => {
    if (!stage) return;
    update((draft) => {
      const target = draft.stages.find((s) => s.id === stage.id);
      if (target) Object.assign(target, patch);
    });
  };

  const addStage = () => {
    update((draft) => {
      const n = draft.stages.length + 1;
      draft.stages.push({
        id: `ETAPA_${n}`,
        name: `Etapa ${n}`,
        order: draft.stages.length,
        color: '#3B82F6',
        isInitial: false,
        isFinal: false,
        entryActions: [],
        exitActions: [],
      });
    });
  };

  const removeStage = (stageId) => {
    update((draft) => {
      draft.stages = draft.stages.filter((s) => s.id !== stageId);
      draft.transitions = (draft.transitions || []).filter(
        (t) => t.fromStage !== stageId && t.toStage !== stageId,
      );
      draft.stages.forEach((s, i) => { s.order = i; });
    });
    if (selectedStageId === stageId) setSelectedStageId(config?.stages?.[0]?.id || null);
  };

  const removeTransition = (id) => {
    update((draft) => {
      draft.transitions = (draft.transitions || []).filter((t) => t.id !== id);
    });
  };

  if (!config) return <p>Cargando configuración del pipeline…</p>;

  return (
    <div className="builder-layout">
      <div className="builder-canvas">
        <ReactFlow
          nodes={nodes}
          edges={edges}
          onNodesChange={onNodesChange}
          onConnect={onConnect}
          fitView
          deleteKeyCode={null}
        >
          <Background />
          <Controls showInteractive={false} />
        </ReactFlow>
        <p className="builder-hint">
          Arrastra un nodo para reordenar visualmente · Conecta dos nodos para crear una transición ·
          Click en un nodo para editarlo. Las posiciones no se persisten (solo la estructura).
        </p>
      </div>

      <aside className="builder-panel">
        <h3>Etapa seleccionada</h3>
        {stage ? (
          <form className="builder-form" onSubmit={(e) => e.preventDefault()}>
            <label>
              Id (slug)
              <input value={stage.id} disabled title="El id no se edita en Fase 1 para no romper transiciones" />
            </label>
            <label>
              Nombre visible
              <input
                value={stage.name || ''}
                maxLength={50}
                onChange={(e) => patchStage({ name: e.target.value })}
              />
            </label>
            <label>
              Color
              <input
                type="color"
                value={stage.color || '#6B7280'}
                onChange={(e) => patchStage({ color: e.target.value })}
              />
            </label>
            <label>
              Orden
              <input
                type="number"
                min="0"
                value={stage.order ?? 0}
                onChange={(e) => patchStage({ order: Number(e.target.value) })}
              />
            </label>
            <label>
              Límite WIP (0 = sin límite)
              <input
                type="number"
                min="0"
                value={stage.wipLimit ?? ''}
                placeholder="Sin límite"
                onChange={(e) => patchStage({ wipLimit: e.target.value === '' ? null : Number(e.target.value) })}
              />
            </label>
            <label className="builder-check">
              <input
                type="checkbox"
                checked={!!stage.isInitial}
                onChange={(e) => patchStage({ isInitial: e.target.checked })}
              /> Etapa inicial
            </label>
            <label className="builder-check">
              <input
                type="checkbox"
                checked={!!stage.isFinal}
                onChange={(e) => patchStage({ isFinal: e.target.checked })}
              /> Etapa final
            </label>
            <button type="button" className="btn-danger" onClick={() => removeStage(stage.id)}>
              Eliminar etapa
            </button>
          </form>
        ) : (
          <p>Selecciona un nodo del canvas.</p>
        )}

        <button type="button" className="btn-primary" onClick={addStage}>
          + Agregar etapa
        </button>

        <h3>Transiciones ({config.transitions?.length || 0})</h3>
        <ul className="builder-transitions">
          {(config.transitions || []).map((t) => (
            <li key={t.id}>
              <span title={t.id}>{t.fromStage} → {t.toStage}{t.label ? ` (${t.label})` : ''}</span>
              <button type="button" className="btn-danger btn-sm" onClick={() => removeTransition(t.id)}>
                Quitar
              </button>
            </li>
          ))}
          {(!config.transitions || config.transitions.length === 0) && <li>Sin transiciones. Conecta nodos en el canvas.</li>}
        </ul>
      </aside>
    </div>
  );
};

export default PipelineBuilder;
