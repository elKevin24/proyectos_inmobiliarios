import { useMemo, useState } from 'react';
import {
  DndContext, DragOverlay, PointerSensor, useSensor, useSensors,
  useDraggable, useDroppable,
} from '@dnd-kit/core';
import './visual.css';

const formatValue = (key, value) => {
  if (value == null || value === '') return '—';
  if (['precioFinal', 'precioBase', 'precioTotal'].includes(key)) {
    return new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' }).format(Number(value) || 0);
  }
  if (key === 'area') return `${value} m²`;
  return String(value);
};

const KanbanCard = ({ item, fields, isOverlay = false }) => {
  const { attributes, listeners, setNodeRef, transform, isDragging } = useDraggable({
    id: String(item.id),
    data: { item },
  });
  const style = transform && !isOverlay
    ? { transform: `translate3d(${transform.x}px, ${transform.y}px, 0)` }
    : undefined;

  return (
    <div
      ref={isOverlay ? undefined : setNodeRef}
      className={`kanban-card${isDragging && !isOverlay ? ' kanban-card--dragging' : ''}${isOverlay ? ' kanban-card--overlay' : ''}`}
      style={style}
      {...(isOverlay ? {} : listeners)}
      {...(isOverlay ? {} : attributes)}
    >
      <div className="kanban-card__title">
        {item.numeroLote ? `Lote ${item.numeroLote}` : `Terreno #${item.id}`}
        {item.manzana ? <span className="kanban-card__sub"> · Mz. {item.manzana}</span> : null}
      </div>
      <div className="kanban-card__fields">
        {fields.filter((f) => f !== 'numeroLote' && f !== 'manzana').map((field) => (
          <span key={field} className="kanban-card__field">
            {formatValue(field, item[field])}
          </span>
        ))}
      </div>
    </div>
  );
};

const KanbanColumn = ({ stage, items, fields }) => {
  const { setNodeRef, isOver } = useDroppable({ id: stage.id });
  const wipReached = stage.wipLimit > 0 && items.length >= stage.wipLimit;
  return (
    <section
      ref={setNodeRef}
      className={`kanban-column${isOver ? ' kanban-column--over' : ''}`}
      style={{ '--stage-color': stage.color || '#6B7280' }}
    >
      <header className="kanban-column__header">
        <span className="kanban-column__dot" />
        <h3>{stage.name}</h3>
        <span className="kanban-column__count">{items.length}{stage.wipLimit > 0 ? ` / ${stage.wipLimit}` : ''}</span>
      </header>
      {wipReached && <p className="kanban-column__wip">Límite WIP alcanzado</p>}
      <div className="kanban-column__body">
        {items.map((item) => (
          <KanbanCard key={item.id} item={item} fields={fields} />
        ))}
        {items.length === 0 && <p className="kanban-column__empty">Sin tarjetas</p>}
      </div>
    </section>
  );
};

/**
 * Tablero Kanban runtime (Fase 1): las columnas salen de la configuración
 * del pipeline; al soltar una card llama a onMove(item, fromStage, toStage),
 * que decide la ejecución real (típicamente POST /pipeline/execute).
 */
const KanbanBoard = ({ config, items = [], onMove }) => {
  const [activeItem, setActiveItem] = useState(null);
  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 6 } }),
  );

  const stages = useMemo(
    () => [...(config?.stages || [])].sort((a, b) => (a.order ?? 0) - (b.order ?? 0)),
    [config],
  );
  const fields = config?.uiConfig?.cardFields?.length
    ? config.uiConfig.cardFields
    : ['numeroLote', 'manzana', 'precioFinal', 'estado'];

  const byStage = useMemo(() => {
    const map = new Map(stages.map((s) => [s.id, []]));
    const unmatched = [];
    items.forEach((item) => {
      const estado = String(item.estado || '').toUpperCase();
      const stage = stages.find((s) => s.id.toUpperCase() === estado);
      if (stage) map.get(stage.id).push(item);
      else unmatched.push(item);
    });
    return { map, unmatched };
  }, [stages, items]);

  const handleDragEnd = (event) => {
    const { active, over } = event;
    setActiveItem(null);
    if (!over || !onMove) return;
    const item = active.data.current?.item;
    const toStage = over.id;
    if (toStage === '__sin_etapa__') return; // columna informativa: no es destino válido
    const fromStage = stages.find((s) => s.id.toUpperCase() === String(item?.estado || '').toUpperCase())?.id;
    if (!item || !fromStage || fromStage === toStage) return;
    onMove(item, fromStage, toStage);
  };

  if (!stages.length) {
    return <p className="kanban-empty-config">No hay un pipeline configurado. Crea uno en el Pipeline Builder.</p>;
  }

  return (
    <DndContext
      sensors={sensors}
      onDragStart={(e) => setActiveItem(e.active.data.current?.item || null)}
      onDragCancel={() => setActiveItem(null)}
      onDragEnd={handleDragEnd}
    >
      <div className="kanban-board">
        {stages.map((stage) => (
          <KanbanColumn key={stage.id} stage={stage} items={byStage.map.get(stage.id) || []} fields={fields} />
        ))}
        {byStage.unmatched.length > 0 && (
          <KanbanColumn
            stage={{ id: '__sin_etapa__', name: 'Sin etapa', color: '#9CA3AF' }}
            items={byStage.unmatched}
            fields={fields}
          />
        )}
      </div>
      <DragOverlay>
        {activeItem ? <KanbanCard item={activeItem} fields={fields} isOverlay /> : null}
      </DragOverlay>
    </DndContext>
  );
};

export default KanbanBoard;
