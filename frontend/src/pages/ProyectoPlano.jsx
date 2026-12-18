import { useEffect, useMemo, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { FaArrowLeft, FaRobot, FaPencilAlt } from 'react-icons/fa';
import useProyectoStore from '../store/proyectoStore';
import useTerrenoStore from '../store/terrenoStore';
import proyectoService from '../services/proyectoService';
import PlanoViewer from '../components/PlanoViewer';
import '../styles/Proyectos.css';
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

function ProyectoPlano() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { selectedProyecto, fetchProyectoById, isLoading } = useProyectoStore();
  const { fetchTerrenos } = useTerrenoStore();

  const [planoData, setPlanoData] = useState(null); // { imageUrl, terrenos, config } vía plano-interactivo
  const [fallbackTerrenos, setFallbackTerrenos] = useState([]);
  const [selectedTerreno, setSelectedTerreno] = useState(null);
  const [estadoFilter, setEstadoFilter] = useState('TODOS');
  const [search, setSearch] = useState('');

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        await fetchProyectoById(id);
      } catch (error) {
        console.error('Error loading proyecto:', error);
      }
      try {
        // Fuente correcta Fase 2: plano-interactivo trae coordenadas + config visual
        const data = await proyectoService.getPlanoInteractivo(id);
        if (cancelled) return;
        setPlanoData({
          imageUrl: resolvePlanoUrl(data.planoUrl),
          terrenos: data.terrenos || [],
          config: data.visualConfig || null,
        });
      } catch (error) {
        // Fallback al flujo histórico (store de terrenos + imagen del proyecto)
        console.warn('Plano interactivo no disponible, usando flujo legacy:', error);
        try {
          const terrenos = await fetchTerrenos({ proyectoId: id });
          if (!cancelled) setFallbackTerrenos(Array.isArray(terrenos) ? terrenos : []);
        } catch (e) {
          console.error('Error loading terrenos:', e);
        }
      }
    })();
    return () => { cancelled = true; };
  }, [id, fetchProyectoById, fetchTerrenos]);

  const terrenos = planoData ? planoData.terrenos : fallbackTerrenos;
  const imageUrl = planoData ? planoData.imageUrl : selectedProyecto?.archivoPlanoUrl;
  const config = planoData?.config || null;

  const estadosDisponibles = useMemo(
    () => ['TODOS', ...new Set(terrenos.map((t) => t.estado).filter(Boolean))],
    [terrenos],
  );

  const filteredTerrenos = useMemo(() => {
    const q = search.trim().toLowerCase();
    return terrenos.filter((t) => {
      if (estadoFilter !== 'TODOS' && t.estado !== estadoFilter) return false;
      if (!q) return true;
      const haystack = `${t.numeroLote || t.numero || ''} ${t.manzana || ''}`.toLowerCase();
      return haystack.includes(q);
    });
  }, [terrenos, estadoFilter, search]);

  const handleTerrenoClick = (terreno) => {
    setSelectedTerreno(terreno);
  };

  if (isLoading && !selectedProyecto) {
    return (
      <div className="proyectos-container">
        <p>Cargando...</p>
      </div>
    );
  }

  if (!selectedProyecto) {
    return (
      <div className="proyectos-container">
        <p>Proyecto no encontrado</p>
      </div>
    );
  }

  return (
    <div className="proyectos-container">
      <div className="page-header">
        <div>
          <button onClick={() => navigate('/proyectos')} className="btn-back">
            <FaArrowLeft /> Volver
          </button>
          <h1>Plano: {selectedProyecto.nombre}</h1>
          <p>Visualizacion de terrenos en el plano del proyecto</p>
        </div>
        <div className="page-actions">
          <button
            onClick={() => navigate(`/proyectos/${id}/plano/editor`)}
            className="btn btn-secondary"
          >
            <FaPencilAlt /> Editor de Plano
          </button>
          <button
            onClick={() => navigate(`/proyectos/${id}/validar-plano`)}
            className="btn btn-primary"
          >
            <FaRobot /> Validar Plano con OCR
          </button>
        </div>
      </div>

      <div className="plano-filters">
        {estadosDisponibles.map((estado) => (
          <button
            key={estado}
            type="button"
            className={`chip${estadoFilter === estado ? ' is-active' : ''}`}
            onClick={() => setEstadoFilter(estado)}
          >
            {estado === 'TODOS' ? 'Todos' : estado.charAt(0) + estado.slice(1).toLowerCase()}
          </button>
        ))}
        <input
          type="search"
          className="search-input"
          placeholder="Buscar lote o manzana…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      <div className="plano-container">
        <div className="plano-main">
          {imageUrl ? (
            <PlanoViewer
              imageUrl={imageUrl}
              terrenos={filteredTerrenos}
              config={config}
              onTerrenoClick={handleTerrenoClick}
            />
          ) : (
            <div className="no-plano">
              <p>Este proyecto no tiene un plano cargado</p>
              <div className="no-plano-actions">
                <button
                  onClick={() => navigate(`/proyectos/${id}/validar-plano`)}
                  className="btn btn-primary"
                >
                  <FaRobot /> Subir y Validar Plano
                </button>
                <button
                  onClick={() => navigate(`/proyectos/${id}/editar`)}
                  className="btn btn-secondary"
                >
                  Subir Plano (Manual)
                </button>
              </div>
            </div>
          )}
        </div>

        {selectedTerreno && (
          <div className="terreno-detail-panel">
            <h3>Detalles del Terreno</h3>
            <div className="detail-grid">
              <div className="detail-item">
                <span className="detail-label">Numero:</span>
                <span className="detail-value">{selectedTerreno.numeroLote || selectedTerreno.numero}</span>
              </div>
              <div className="detail-item">
                <span className="detail-label">Manzana:</span>
                <span className="detail-value">{selectedTerreno.manzana || 'N/A'}</span>
              </div>
              <div className="detail-item">
                <span className="detail-label">Estado:</span>
                <span className={`badge badge-${(selectedTerreno.estado || '').toLowerCase()}`}>
                  {selectedTerreno.estado}
                </span>
              </div>
              <div className="detail-item">
                <span className="detail-label">Area:</span>
                <span className="detail-value">{selectedTerreno.area} m2</span>
              </div>
              {selectedTerreno.precioBase != null && (
                <div className="detail-item">
                  <span className="detail-label">Precio Base:</span>
                  <span className="detail-value">
                    ${Number(selectedTerreno.precioBase).toLocaleString('es-MX')}
                  </span>
                </div>
              )}
              <div className="detail-item">
                <span className="detail-label">Precio Final:</span>
                <span className="detail-value precio-final">
                  ${Number(selectedTerreno.precioFinal || 0).toLocaleString('es-MX')}
                </span>
              </div>
            </div>
            <div className="detail-actions">
              <button
                onClick={() => navigate(`/terrenos/${selectedTerreno.id}/editar`)}
                className="btn btn-primary"
              >
                Editar Terreno
              </button>
              <button
                onClick={() => setSelectedTerreno(null)}
                className="btn btn-secondary"
              >
                Cerrar
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

export default ProyectoPlano;
