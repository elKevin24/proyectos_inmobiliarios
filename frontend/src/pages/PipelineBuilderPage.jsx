import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import toast from 'react-hot-toast';
import PipelineBuilder from '../components/visual/PipelineBuilder';
import usePipelineBuilderStore from '../store/pipelineBuilderStore';
import visualConfigService from '../services/visualConfigService';
import { validatePipelineConfig } from '../schemas/visualConfigSchemas';
import '../components/visual/visual.css';

/**
 * Página del Pipeline Builder (Fase 1): canvas React Flow + panel de
 * edición, con undo/redo (store) y guardado validado con Zod.
 */
const PipelineBuilderPage = () => {
  const config = usePipelineBuilderStore((s) => s.config);
  const dirty = usePipelineBuilderStore((s) => s.dirty);
  const past = usePipelineBuilderStore((s) => s.past);
  const future = usePipelineBuilderStore((s) => s.future);
  const isLoading = usePipelineBuilderStore((s) => s.isLoading);
  const error = usePipelineBuilderStore((s) => s.error);
  const init = usePipelineBuilderStore((s) => s.init);
  const undo = usePipelineBuilderStore((s) => s.undo);
  const redo = usePipelineBuilderStore((s) => s.redo);
  const markSaved = usePipelineBuilderStore((s) => s.markSaved);
  const setLoading = usePipelineBuilderStore((s) => s.setLoading);
  const setError = usePipelineBuilderStore((s) => s.setError);

  useEffect(() => {
    if (config) return;
    (async () => {
      try {
        setLoading(true);
        const dto = await visualConfigService.getPipelineDefault();
        const pipeline = visualConfigService.extractPipelineConfig(dto);
        if (!pipeline) throw new Error('La respuesta no contiene configuración de pipeline');
        init(pipeline);
      } catch (err) {
        setError('No se pudo cargar el pipeline. Verifica permisos VISUAL_CONFIG_VER (o rol ADMIN).');
        console.error(err);
      } finally {
        setLoading(false);
      }
    })();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleSave = async () => {
    const validation = validatePipelineConfig(config);
    if (!validation.success) {
      validation.errors.forEach((e) => toast.error(e));
      return;
    }
    try {
      await visualConfigService.savePipelineDefault(config);
      markSaved();
      toast.success('Pipeline guardado (nueva versión)');
    } catch (err) {
      const message = err.response?.data?.message || err.response?.data?.error || err.message;
      toast.error(`No se pudo guardar: ${message}`);
    }
  };

  if (isLoading) return <p>Cargando Pipeline Builder…</p>;
  if (error) return <p className="pipeline-modal__error">{error}</p>;

  return (
    <div>
      <div className="pipeline-toolbar">
        <h1>Pipeline Builder</h1>
        {dirty && <span className="pipeline-dirty">Cambios sin guardar</span>}
        <button type="button" className="btn-secondary" onClick={undo} disabled={!past.length}>
          Deshacer
        </button>
        <button type="button" className="btn-secondary" onClick={redo} disabled={!future.length}>
          Rehacer
        </button>
        <button type="button" className="btn-primary" onClick={handleSave} disabled={!config}>
          Guardar pipeline
        </button>
        <Link to="/pipeline" className="btn-secondary">Ver Kanban</Link>
      </div>
      <PipelineBuilder />
    </div>
  );
};

export default PipelineBuilderPage;
