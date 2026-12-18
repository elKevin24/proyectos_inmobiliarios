import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import toast from 'react-hot-toast';
import KanbanBoard from '../components/visual/KanbanBoard';
import visualConfigService, { normalizeTransitionResult } from '../services/visualConfigService';
import terrenoService from '../services/terrenoService';
import '../components/visual/visual.css';

const transitionCreatesRecord = (config, fromStage, toStage) =>
  (config?.transitions || []).some(
    (t) => t.fromStage === fromStage && t.toStage === toStage
      && (t.actions || []).some((a) => a.type === 'CREATE_RECORD'),
  );

/**
 * Kanban runtime del pipeline comercial (Fase 1).
 * Columnas desde la configuración; al arrastrar ejecuta la transición
 * contra el backend y, si la transición crea un registro (apartado),
 * primero pide los datos mínimos del cliente en un modal.
 */
const PipelineKanbanPage = () => {
  const [config, setConfig] = useState(null);
  const [items, setItems] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState(null);
  const [pendingMove, setPendingMove] = useState(null); // {item, fromStage, toStage}
  const [form, setForm] = useState({ clienteNombre: '', clienteEmail: '', clienteTelefono: '', montoApartado: '' });
  const [formError, setFormError] = useState(null);
  const [isExecuting, setIsExecuting] = useState(false);

  useEffect(() => {
    (async () => {
      try {
        setIsLoading(true);
        const [dto, terrenos] = await Promise.all([
          visualConfigService.getPipelineDefault(),
          terrenoService.getAll(),
        ]);
        setConfig(visualConfigService.extractPipelineConfig(dto));
        setItems(terrenos);
      } catch (err) {
        setError('No se pudo cargar el pipeline o los terrenos. Verifica que tu usuario tenga permisos VISUAL_CONFIG_VER/TERRENO_VER.');
        console.error(err);
      } finally {
        setIsLoading(false);
      }
    })();
  }, []);

  const applyMoveLocal = (itemId, toStage) =>
    setItems((prev) => prev.map((i) => (i.id === itemId ? { ...i, estado: toStage } : i)));

  const executeMove = async (item, fromStage, toStage, context = {}) => {
    const previous = items;
    applyMoveLocal(item.id, toStage); // optimista
    setIsExecuting(true);
    try {
      const raw = await visualConfigService.executeTransition({
        entityType: 'TERRENO',
        entityId: item.id,
        fromStage,
        toStage,
        configKey: 'default',
        context,
      });
      const result = normalizeTransitionResult(raw);
      if (!result.success) {
        setItems(previous); // rollback
        toast.error(result.errors[0] || 'La transición no fue aplicada');
        (result.warnings || []).forEach((w) => toast(w, { icon: '⚠️' }));
        return;
      }
      toast.success(`Lote ${item.numeroLote || item.id}: ${fromStage} → ${toStage}`);
      result.executedActions.forEach((a) => {
        if (a.status === 'FAILED') toast.error(`${a.type}: ${a.detail}`);
        else if (a.status === 'SKIPPED') toast(`${a.type}: ${a.detail}`, { icon: '⏭️' });
      });
    } catch (err) {
      setItems(previous);
      const message = err.response?.data?.message || err.response?.data?.error || err.message;
      toast.error(`No se pudo ejecutar la transición: ${message}`);
    } finally {
      setIsExecuting(false);
    }
  };

  const handleMove = (item, fromStage, toStage) => {
    if (transitionCreatesRecord(config, fromStage, toStage)) {
      const precio = Number(item.precioFinal || item.precioBase || 0);
      setForm({
        clienteNombre: '',
        clienteEmail: '',
        clienteTelefono: '',
        montoApartado: precio > 0 ? Math.round(precio * 0.1) : '',
      });
      setFormError(null);
      setPendingMove({ item, fromStage, toStage });
      return;
    }
    executeMove(item, fromStage, toStage);
  };

  const confirmPendingMove = () => {
    if (!pendingMove) return;
    if (!form.clienteNombre.trim()) {
      setFormError('El nombre del cliente es obligatorio para crear el apartado.');
      return;
    }
    const monto = Number(form.montoApartado);
    if (!monto || monto <= 0) {
      setFormError('El monto del apartado debe ser mayor a 0.');
      return;
    }
    const move = pendingMove;
    setPendingMove(null);
    executeMove(move.item, move.fromStage, move.toStage, {
      clienteNombre: form.clienteNombre.trim(),
      clienteEmail: form.clienteEmail.trim() || undefined,
      clienteTelefono: form.clienteTelefono.trim() || undefined,
      montoApartado: monto,
    });
  };

  if (isLoading) return <p>Cargando pipeline comercial…</p>;
  if (error) return <p className="pipeline-modal__error">{error}</p>;

  return (
    <div>
      <div className="pipeline-toolbar">
        <h1>Pipeline Comercial (Kanban)</h1>
        <Link to="/pipeline/builder" className="btn-secondary">Editar pipeline</Link>
      </div>
      <p>Arrastra una tarjeta a otra columna para ejecutar la transición configurada (las acciones CREATE_RECORD crean el apartado real).</p>

      <KanbanBoard config={config} items={items} onMove={handleMove} />

      {pendingMove && (
        <div className="pipeline-modal-backdrop" role="dialog" aria-modal="true">
          <div className="pipeline-modal">
            <h2>Nuevo apartado · Lote {pendingMove.item.numeroLote || pendingMove.item.id}</h2>
            <p>La transición <strong>{pendingMove.fromStage} → {pendingMove.toStage}</strong> crea un apartado real. Completa los datos:</p>
            <label>
              Nombre del cliente *
              <input
                value={form.clienteNombre}
                onChange={(e) => setForm({ ...form, clienteNombre: e.target.value })}
                placeholder="Nombre completo"
                autoFocus
              />
            </label>
            <label>
              Email
              <input
                type="email"
                value={form.clienteEmail}
                onChange={(e) => setForm({ ...form, clienteEmail: e.target.value })}
                placeholder="cliente@email.com"
              />
            </label>
            <label>
              Teléfono
              <input
                value={form.clienteTelefono}
                onChange={(e) => setForm({ ...form, clienteTelefono: e.target.value })}
              />
            </label>
            <label>
              Monto del apartado *
              <input
                type="number"
                min="1"
                value={form.montoApartado}
                onChange={(e) => setForm({ ...form, montoApartado: e.target.value })}
              />
            </label>
            {formError && <p className="pipeline-modal__error">{formError}</p>}
            <div className="pipeline-modal__actions">
              <button type="button" className="btn-secondary" onClick={() => setPendingMove(null)} disabled={isExecuting}>
                Cancelar
              </button>
              <button type="button" className="btn-primary" onClick={confirmPendingMove} disabled={isExecuting}>
                {isExecuting ? 'Creando…' : 'Crear apartado'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default PipelineKanbanPage;
