import { useCallback, useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { FaArrowLeft } from 'react-icons/fa';
import proyectoService from '../services/proyectoService';
import visualConfigService from '../services/visualConfigService';
import usePlanoEditorStore from '../store/planoEditorStore';
import PlanoEditor from '../components/visual/PlanoEditor';
import '../components/visual/planoEditor.css';

const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

function resolvePlanoUrl(planoUrl) {
  if (!planoUrl) return null;
  if (planoUrl.startsWith('http')) return planoUrl;
  try {
    return new URL(API_BASE).origin + planoUrl;
  } catch {
    return planoUrl;
  }
}

/**
 * Página del Plano Editor (Fase 2): carga plano interactivo + config
 * visual del proyecto y monta el editor.
 */
const PlanoEditorPage = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const init = usePlanoEditorStore((s) => s.init);
  const setLoading = usePlanoEditorStore((s) => s.setLoading);
  const setError = usePlanoEditorStore((s) => s.setError);
  const isLoading = usePlanoEditorStore((s) => s.isLoading);
  const error = usePlanoEditorStore((s) => s.error);

  const [planoData, setPlanoData] = useState(null);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await proyectoService.getPlanoInteractivo(id);
      let config = data.visualConfig || null;
      if (!config) {
        const dto = await visualConfigService.getPlanoConfig(id);
        config = visualConfigService.extractPipelineConfig(dto);
      }
      init(config);
      setPlanoData({
        imageUrl: resolvePlanoUrl(data.planoUrl),
        terrenos: data.terrenos || [],
      });
    } catch (err) {
      console.error(err);
      setError('No se pudo cargar el plano del proyecto. Verifica permisos (VISUAL_CONFIG_VER / PROYECTO_VER).');
    } finally {
      setLoading(false);
    }
  }, [id, init, setLoading, setError]);

  useEffect(() => {
    load();
  }, [load]);

  if (isLoading) return <p>Cargando editor de plano…</p>;
  if (error) return <p className="pipeline-modal__error">{error}</p>;

  return (
    <div className="proyectos-container">
      <div className="page-header">
        <div>
          <button onClick={() => navigate(`/proyectos/${id}/plano`)} className="btn-back">
            <FaArrowLeft /> Volver al plano
          </button>
          <h1>Editor de Plano</h1>
          <p>Dibuja lotes sobre la imagen, personaliza capas y estilos, y crea los terrenos.</p>
        </div>
      </div>

      {planoData && (
        <PlanoEditor
          proyectoId={id}
          imageUrl={planoData.imageUrl}
          terrenos={planoData.terrenos}
          onTerrenosCreated={load}
        />
      )}
    </div>
  );
};

export default PlanoEditorPage;
