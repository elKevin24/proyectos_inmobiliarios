import { useEffect, useMemo, useRef, useState } from 'react';
import { MapContainer, ImageOverlay, Polygon, Circle, CircleMarker, Polyline, useMap, useMapEvents } from 'react-leaflet';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import toast from 'react-hot-toast';
import {
  FaSave, FaUndo, FaRedo, FaDrawPolygon, FaSquare, FaCircle, FaMapMarkerAlt, FaRuler, FaTrash, FaPlus, FaRobot,
} from 'react-icons/fa';
import usePlanoEditorStore from '../../store/planoEditorStore';
import visualConfigService from '../../services/visualConfigService';
import terrenoService from '../../services/terrenoService';
import ImageUploader from '../ImageUploader';
import api from '../../services/api';
import { validatePlanoConfig } from '../../schemas/visualConfigSchemas';
import { cvPixelsToPlano, latLngToPlanoPoint, circleRadius } from '../../utils/planoCoordinates';
import './planoEditor.css';

function SetBounds({ bounds }) {
  const map = useMap();
  useEffect(() => {
    if (bounds) map.fitBounds(bounds);
    map.doubleClickZoom.disable();
  }, [map, bounds]);
  return null;
}

const toPositions = (puntos) => (puntos || []).map((p) => [p.y, p.x]);

function shoelace(puntos) {
  let sum = 0;
  for (let i = 0; i < puntos.length; i++) {
    const a = puntos[i];
    const b = puntos[(i + 1) % puntos.length];
    sum += a.x * b.y - b.x * a.y;
  }
  return Math.abs(sum / 2);
}

/** Snap espejo del PlanoEngine backend: VERTEX > EDGE > GRID. */
function applySnap(point, polylines, config) {
  const snap = config?.snap;
  if (!snap) return point;
  const tolerance = snap.tolerance ?? 10;
  const flat = polylines.flat();

  if (snap.vertices !== false) {
    let best = null;
    let bestD = Infinity;
    flat.forEach((p) => {
      const d = Math.hypot(p.x - point.x, p.y - point.y);
      if (d < bestD) { bestD = d; best = p; }
    });
    if (best && bestD <= tolerance) return { x: best.x, y: best.y };
  }
  if (snap.edges !== false) {
    let best = null;
    let bestD = Infinity;
    polylines.forEach((line) => {
      for (let i = 1; i < line.length; i++) {
        const a = line[i - 1];
        const b = line[i];
        const dx = b.x - a.x;
        const dy = b.y - a.y;
        const lenSq = dx * dx + dy * dy;
        if (!lenSq) continue;
        const t = Math.max(0, Math.min(1, ((point.x - a.x) * dx + (point.y - a.y) * dy) / lenSq));
        const px = a.x + t * dx;
        const py = a.y + t * dy;
        const d = Math.hypot(px - point.x, py - point.y);
        if (d < bestD) { bestD = d; best = { x: px, y: py }; }
      }
    });
    if (best && bestD <= tolerance) return best;
  }
  const gridForced = snap.grid === true || config?.grid?.forcedSnap === true;
  const cell = config?.grid?.cellSize;
  if (gridForced && cell > 0) {
    return { x: Math.round(point.x / cell) * cell, y: Math.round(point.y / cell) * cell };
  }
  return point;
}

/**
 * Editor visual del plano (Fase 2): dibuja lotes sobre la imagen del
 * proyecto (CRS.Simple), respeta capas/herramientas/snap del config y
 * crea terrenos reales desde los borradores confirmados.
 */
const PlanoEditor = ({ proyectoId, imageUrl, terrenos = [], onTerrenosCreated }) => {
  const config = usePlanoEditorStore((s) => s.config);
  const dirty = usePlanoEditorStore((s) => s.dirty);
  const past = usePlanoEditorStore((s) => s.past);
  const future = usePlanoEditorStore((s) => s.future);
  const update = usePlanoEditorStore((s) => s.update);
  const undo = usePlanoEditorStore((s) => s.undo);
  const redo = usePlanoEditorStore((s) => s.redo);
  const markSaved = usePlanoEditorStore((s) => s.markSaved);

  const [imageBounds, setImageBounds] = useState(null);
  const [imageDims, setImageDims] = useState(null);
  const [showCvPanel, setShowCvPanel] = useState(false);
  const [cvStatus, setCvStatus] = useState('idle'); // idle | processing | done | error
  const [cvMessage, setCvMessage] = useState('');
  const [cvPercent, setCvPercent] = useState(0);
  const [cvSuggestions, setCvSuggestions] = useState([]);
  const [cvAddedIds, setCvAddedIds] = useState([]);
  const sseRef = useRef(null);
  const [tool, setTool] = useState('polygon');
  const [currentPoints, setCurrentPoints] = useState([]);
  const [drafts, setDrafts] = useState([]);
  const [selectedDraftId, setSelectedDraftId] = useState(null);
  const [measure, setMeasure] = useState(null);
  const [isSaving, setIsSaving] = useState(false);
  const [isCreating, setIsCreating] = useState(false);

  useEffect(() => {
    if (!imageUrl) return;
    const img = new Image();
    img.onload = () => {
      const height = 100;
      const width = height * (img.width / img.height);
      setImageBounds([[-height / 2, -width / 2], [height / 2, width / 2]]);
      setImageDims({ width: img.width, height: img.height });
    };
    img.src = imageUrl;
  }, [imageUrl]);

  const tools = config?.tools || {};
  const toolEnabled = (name, fallback = true) => tools[name] !== false && fallback;
  const lotesLayer = config?.layers?.find((l) => l.id === 'lotes' || l.dataSource === 'terrenos');
  const lotesVisible = !lotesLayer || lotesLayer.visible !== false;

  const existingPolylines = useMemo(() => {
    const fromTerrenos = terrenos
      .map((t) => t.coordenadas?.puntos || [])
      .filter((p) => p.length > 0);
    const fromDrafts = drafts.map((d) => d.puntos);
    return [...fromTerrenos, ...fromDrafts, ...(currentPoints.length ? [currentPoints] : [])];
  }, [terrenos, drafts, currentPoints]);

  const handleMapClick = (latlng) => {
    const snapped = applySnap(latLngToPlanoPoint(latlng), existingPolylines, config);

    if (tool === 'measure') {
      if (!measure) {
        setMeasure([snapped]);
      } else {
        const a = measure[0];
        const dist = Math.hypot(snapped.x - a.x, snapped.y - a.y).toFixed(2);
        toast(`Distancia: ${dist} unidades de plano`);
        setMeasure(null);
      }
      return;
    }
    if (tool === 'circle') {
      const next = [...currentPoints, snapped];
      if (next.length === 2) {
        addDraft('circulo', next);
        setCurrentPoints([]);
      } else {
        setCurrentPoints(next);
      }
      return;
    }
    if (tool === 'marker') {
      addDraft('punto', [snapped]);
      setTool('polygon');
      return;
    }
    if (tool === 'rectangle') {
      const next = [...currentPoints, snapped];
      if (next.length === 2) {
        const [a, b] = next;
        const rect = [
          { x: Math.min(a.x, b.x), y: Math.min(a.y, b.y) },
          { x: Math.max(a.x, b.x), y: Math.min(a.y, b.y) },
          { x: Math.max(a.x, b.x), y: Math.max(a.y, b.y) },
          { x: Math.min(a.x, b.x), y: Math.max(a.y, b.y) },
        ];
        addDraft('rectangulo', rect);
        setCurrentPoints([]);
      } else {
        setCurrentPoints(next);
      }
      return;
    }
    // polygon (default)
    setCurrentPoints((prev) => [...prev, snapped]);
  };

  useEffect(() => () => sseRef.current?.close(), []);

  const addDraft = (tipo, puntos, preset = {}) => {
    const draft = {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
      tipo,
      puntos,
      numeroLote: preset.numeroLote || '',
      manzana: preset.manzana || '',
      area: preset.area || '',
      precioBase: '',
    };
    setDrafts((prev) => [...prev, draft]);
    setSelectedDraftId(draft.id);
  };

  const completePolygon = () => {
    if (currentPoints.length < 3) {
      toast.error('El polígono necesita al menos 3 puntos');
      return;
    }
    addDraft('poligono', currentPoints);
    setCurrentPoints([]);
  };

  const patchDraft = (id, patch) => {
    setDrafts((prev) => prev.map((d) => (d.id === id ? { ...d, ...patch } : d)));
  };

  const removeDraft = (id) => {
    setDrafts((prev) => prev.filter((d) => d.id !== id));
    if (selectedDraftId === id) setSelectedDraftId(null);
  };

  const ClickHandler = () => {
    useMapEvents({
      click: (e) => handleMapClick(e.latlng),
      dblclick: () => { if (tool === 'polygon') completePolygon(); },
    });
    return null;
  };

  const patchLayer = (layerId, patch) => {
    update((draft) => {
      const layer = draft.layers?.find((l) => l.id === layerId);
      if (layer) Object.assign(layer, patch);
    });
  };

  const patchStateStyle = (estado, patch) => {
    update((draft) => {
      draft.stateStyles = draft.stateStyles || {};
      draft.stateStyles[estado] = { ...(draft.stateStyles[estado] || {}), ...patch };
    });
  };

  const handleSaveConfig = async () => {
    const validation = validatePlanoConfig(config);
    if (!validation.success) {
      validation.errors.forEach((e) => toast.error(e));
      return;
    }
    setIsSaving(true);
    try {
      await visualConfigService.savePlanoConfig(proyectoId, config);
      markSaved();
      toast.success('Configuración del plano guardada');
    } catch (err) {
      toast.error(`No se pudo guardar la configuración: ${err.response?.data?.message || err.message}`);
    } finally {
      setIsSaving(false);
    }
  };

  const handleCreateTerrenos = async () => {
    const valid = drafts.filter((d) => d.numeroLote.trim() && Number(d.area) > 0);
    if (!valid.length) {
      toast.error('Completa número de lote y área en al menos un borrador');
      return;
    }
    setIsCreating(true);
    let created = 0;
    const failed = [];
    for (const draft of valid) {
      try {
        await terrenoService.create({
          proyectoId: Number(proyectoId),
          numeroLote: draft.numeroLote.trim(),
          manzana: draft.manzana.trim() || undefined,
          area: Number(draft.area),
          precioBase: draft.precioBase ? Number(draft.precioBase) : undefined,
          coordenadasPlano: { tipo: draft.tipo, puntos: draft.puntos },
        });
        created++;
        setDrafts((prev) => prev.filter((d) => d.id !== draft.id));
      } catch (err) {
        failed.push(`${draft.numeroLote}: ${err.response?.data?.message || err.message}`);
      }
    }
    setIsCreating(false);
    if (created) toast.success(`${created} terreno(s) creado(s) desde el plano`);
    failed.forEach((f) => toast.error(f));
    if (created && onTerrenosCreated) onTerrenosCreated();
  };

  // ===== Sugerencias CV (Fase 2, flujo 2.3 del plan) =====
  // Convierte píxeles de imagen (CV) a coordenadas del plano CRS.Simple
  // centrado: lng = (px/ancho - 0.5) * anchoPlano, lat = (0.5 - py/alto) * 100.
  const cvToPlano = (puntosPx) => cvPixelsToPlano(puntosPx, imageDims);

  const handleCvUploadSuccess = async (archivoResponse) => {
    if (!archivoResponse) return;
    setCvStatus('processing');
    setCvMessage('Enviando plano al servidor...');
    setCvPercent(5);
    setCvSuggestions([]);
    setCvAddedIds([]);
    try {
      const initRes = await api.post(
        `/proyectos/${proyectoId}/planos/analizar`,
        { nombreAlmacenado: archivoResponse.nombreAlmacenado },
        { headers: { 'Content-Type': 'application/json' } },
      );
      const { sseUrl } = initRes.data;
      const token = localStorage.getItem('access_token');
      const eventSource = new EventSource(
        `${import.meta.env.VITE_API_URL || 'http://localhost:8080'}${sseUrl}?token=${encodeURIComponent(token || '')}`,
      );
      sseRef.current = eventSource;

      eventSource.addEventListener('progreso', (e) => {
        const data = JSON.parse(e.data);
        setCvMessage(data.paso || 'Procesando...');
        setCvPercent(data.porcentaje || 0);
      });

      eventSource.addEventListener('completado', (e) => {
        eventSource.close();
        const resultado = JSON.parse(e.data);
        const lotes = (resultado.lotes || []).map((lote) => ({
          idTemporal: lote.id_temporal,
          numeroDetectado: lote.numero_lote_detectado || '',
          areaDetectada: lote.area_detectada || '',
          confianza: lote.confianza_ocr != null ? Number(lote.confianza_ocr) : null,
          puntos: cvToPlano(lote.poligono || []),
        })).filter((s) => s.puntos.length >= 3);
        setCvSuggestions(lotes);
        setCvStatus('done');
        setCvMessage(lotes.length
          ? `${lotes.length} lote(s) detectado(s). Agrégalos a la capa Lotes para corregirlos y crearlos.`
          : 'No se detectaron lotes en el plano.');
      });

      eventSource.addEventListener('error', (e) => {
        eventSource.close();
        let msg = 'Error al procesar el plano.';
        try {
          msg = JSON.parse(e.data)?.mensaje || msg;
        } catch {
          // Evento SSE de error sin payload JSON válido
        }
        setCvStatus('error');
        setCvMessage(`OCR no disponible: ${msg}`);
      });

      eventSource.onerror = () => {
        eventSource.close();
        setCvStatus('error');
        setCvMessage('Se perdió la conexión con el servidor. Intenta de nuevo.');
      };
    } catch (err) {
      setCvStatus('error');
      setCvMessage(`No se pudo iniciar el análisis: ${err.response?.data?.message || err.message}`);
    }
  };

  const addSuggestionAsDraft = (suggestion) => {
    const areaNum = parseFloat(String(suggestion.areaDetectada).replace(/[^0-9.]/g, ''));
    addDraft('poligono', suggestion.puntos, {
      numeroLote: suggestion.numeroDetectado || '',
      area: Number.isFinite(areaNum) && areaNum > 0 ? String(areaNum) : '',
    });
    setCvAddedIds((prev) => [...prev, suggestion.idTemporal]);
    toast.success(`Sugerencia ${suggestion.numeroDetectado || ''} agregada como borrador ✓`);
  };

  if (!imageUrl || !imageBounds) {
    return <p className="plano-editor-empty">Este proyecto no tiene imagen de plano cargada. Súbela desde la vista del plano o el formulario del proyecto.</p>;
  }

  const selectedDraft = drafts.find((d) => d.id === selectedDraftId) || null;
  const estados = Object.keys(config?.stateStyles || ['DISPONIBLE', 'APARTADO', 'VENDIDO', 'RESERVADO']);

  const styleForEstado = (estado) => {
    const s = config?.stateStyles?.[estado];
    return {
      color: s?.strokeColor || s?.fillColor || '#3498db',
      fillColor: s?.fillColor || '#3498db',
      fillOpacity: s?.fillOpacity ?? 0.3,
      opacity: s?.strokeOpacity ?? 1,
      weight: s?.strokeWidth ?? 2,
    };
  };

  return (
    <div className="plano-editor">
      <div className="pipeline-toolbar">
        {dirty && <span className="pipeline-dirty">Config sin guardar</span>}
        <button type="button" className="btn-secondary" onClick={undo} disabled={!past.length}><FaUndo /> Deshacer</button>
        <button type="button" className="btn-secondary" onClick={redo} disabled={!future.length}><FaRedo /> Rehacer</button>
        <button type="button" className="btn-primary" onClick={handleSaveConfig} disabled={isSaving || !config}>
          <FaSave /> {isSaving ? 'Guardando…' : 'Guardar configuración'}
        </button>
      </div>

      <div className="plano-editor-tools">
        {toolEnabled('polygon') && (
          <button type="button" className={tool === 'polygon' ? 'btn-primary' : 'btn-secondary'} onClick={() => { setTool('polygon'); setCurrentPoints([]); }}>
            <FaDrawPolygon /> Polígono
          </button>
        )}
        {toolEnabled('rectangle') && (
          <button type="button" className={tool === 'rectangle' ? 'btn-primary' : 'btn-secondary'} onClick={() => { setTool('rectangle'); setCurrentPoints([]); }}>
            <FaSquare /> Rectángulo
          </button>
        )}
        {toolEnabled('circle') && (
          <button type="button" className={tool === 'circle' ? 'btn-primary' : 'btn-secondary'} onClick={() => { setTool('circle'); setCurrentPoints([]); }}>
            <FaCircle /> Círculo
          </button>
        )}
        {toolEnabled('marker') && (
          <button type="button" className={tool === 'marker' ? 'btn-primary' : 'btn-secondary'} onClick={() => setTool('marker')}>
            <FaMapMarkerAlt /> Marcador
          </button>
        )}
        {toolEnabled('measure') && (
          <button type="button" className={tool === 'measure' ? 'btn-primary' : 'btn-secondary'} onClick={() => { setTool('measure'); setMeasure(null); }}>
            <FaRuler /> Medir
          </button>
        )}
        {tool === 'polygon' && currentPoints.length > 0 && (
          <button type="button" className="btn-primary" onClick={completePolygon}>
            Completar ({currentPoints.length} pts)
          </button>
        )}
        {currentPoints.length > 0 && (
          <button type="button" className="btn-secondary" onClick={() => setCurrentPoints([])}>Cancelar dibujo</button>
        )}
        <span className="plano-editor-hint">
          {tool === 'polygon' && 'Clic para agregar vértices · doble clic o Completar para cerrar'}
          {tool === 'rectangle' && 'Clic en dos esquinas opuestas'}
          {tool === 'circle' && 'Clic en el centro y luego en el borde'}
          {tool === 'marker' && 'Clic para colocar el marcador'}
          {tool === 'measure' && 'Clic en dos puntos para medir'}
        </span>
      </div>

      <div className="plano-editor-layout">
        <div className="plano-editor-canvas">
          <MapContainer center={[0, 0]} zoom={1} crs={L.CRS.Simple} style={{ height: '620px', width: '100%', backgroundColor: '#f5f5f5' }}>
            <SetBounds bounds={imageBounds} />
            <ImageOverlay url={imageUrl} bounds={imageBounds} opacity={1} />
            <ClickHandler />

            {lotesVisible && terrenos.map((t) => (t.coordenadas?.puntos?.length > 0) && (
              t.coordenadas.tipo === 'circulo'
                ? (
                  <Circle key={t.id} center={toPositions(t.coordenadas.puntos)[0]} radius={circleRadius(t.coordenadas.puntos)} pathOptions={styleForEstado(t.estado)} />
                ) : t.coordenadas.tipo === 'punto'
                ? (
                  <CircleMarker key={t.id} center={toPositions(t.coordenadas.puntos)[0]} radius={8} pathOptions={styleForEstado(t.estado)} />
                ) : (
                  <Polygon key={t.id} positions={toPositions(t.coordenadas.puntos)} pathOptions={styleForEstado(t.estado)} />
                )
            ))}

            {cvSuggestions.filter((s) => !cvAddedIds.includes(s.idTemporal)).map((s) => (
              <Polygon
                key={`cv-${s.idTemporal}`}
                positions={toPositions(s.puntos)}
                pathOptions={{ color: '#f97316', fillColor: '#f97316', fillOpacity: 0.12, weight: 2, dashArray: '8 5' }}
              />
            ))}

            {drafts.map((d) => (
              d.tipo === 'circulo' ? (
                <Circle
                  key={d.id}
                  center={toPositions(d.puntos)[0]}
                  radius={circleRadius(d.puntos)}
                  pathOptions={{
                    color: d.id === selectedDraftId ? '#2563eb' : '#7c3aed',
                    fillColor: '#2563eb', fillOpacity: 0.25, weight: d.id === selectedDraftId ? 3 : 2, dashArray: '6 4',
                  }}
                  eventHandlers={{ click: () => setSelectedDraftId(d.id) }}
                />
              ) : d.tipo === 'punto'
                ? <CircleMarker key={d.id} center={toPositions(d.puntos)[0]} radius={9} pathOptions={{ color: '#2563eb', fillColor: '#2563eb', fillOpacity: 0.7 }} eventHandlers={{ click: () => setSelectedDraftId(d.id) }} />
                : (
                  <Polygon
                    key={d.id}
                    positions={toPositions(d.puntos)}
                    pathOptions={{
                      color: d.id === selectedDraftId ? '#2563eb' : '#7c3aed',
                      fillColor: '#2563eb', fillOpacity: 0.25, weight: d.id === selectedDraftId ? 3 : 2, dashArray: '6 4',
                    }}
                    eventHandlers={{ click: () => setSelectedDraftId(d.id) }}
                  />
                )
            ))}

            {currentPoints.length > 1 && (
              <Polyline positions={toPositions(currentPoints)} pathOptions={{ color: '#2563eb', dashArray: '4 4' }} />
            )}
            {currentPoints.map((p, i) => (
              <CircleMarker key={i} center={[p.y, p.x]} radius={4} pathOptions={{ color: '#2563eb', fillColor: '#fff', fillOpacity: 1 }} />
            ))}
            {measure && <CircleMarker center={[measure[0].y, measure[0].x]} radius={5} pathOptions={{ color: '#dc2626', fillColor: '#dc2626' }} />}
          </MapContainer>
        </div>

        <aside className="plano-editor-panel">
          <h3>Capas</h3>
          <ul className="plano-layer-list">
            {(config?.layers || []).map((layer) => (
              <li key={layer.id}>
                <label className="plano-layer-row">
                  <input
                    type="checkbox"
                    checked={layer.visible !== false}
                    disabled={layer.locked}
                    onChange={(e) => patchLayer(layer.id, { visible: e.target.checked })}
                  />
                  <span>{layer.name}</span>
                </label>
                <label className="plano-layer-lock">
                  <input
                    type="checkbox"
                    checked={!!layer.locked}
                    onChange={(e) => patchLayer(layer.id, { locked: e.target.checked })}
                  /> Bloqueada
                </label>
              </li>
            ))}
          </ul>

          <h3>Estilo por estado</h3>
          {estados.map((estado) => (
            <div key={estado} className="plano-style-row">
              <span>{estado}</span>
              <input
                type="color"
                value={config?.stateStyles?.[estado]?.fillColor || '#4CAF50'}
                onChange={(e) => patchStateStyle(estado, { fillColor: e.target.value, strokeColor: e.target.value })}
              />
              <input
                type="range" min="0" max="1" step="0.05"
                value={config?.stateStyles?.[estado]?.fillOpacity ?? 0.3}
                onChange={(e) => patchStateStyle(estado, { fillOpacity: Number(e.target.value) })}
                title="Opacidad de relleno"
              />
            </div>
          ))}
          <label className="plano-field">
            Plantilla de etiqueta (capa Lotes)
            <input
              type="text"
              placeholder="{{numeroLote}} - {{area}} m²"
              value={lotesLayer?.labelTemplate || ''}
              onChange={(e) => lotesLayer && patchLayer(lotesLayer.id, { labelTemplate: e.target.value })}
            />
          </label>
          <label className="plano-field">
            Tolerancia de snap
            <input
              type="number" min="0"
              value={config?.snap?.tolerance ?? 10}
              onChange={(e) => update((draft) => { draft.snap = { ...(draft.snap || {}), tolerance: Number(e.target.value) }; })}
            />
          </label>

          <button
            type="button"
            className={showCvPanel ? 'btn-secondary' : 'btn-primary'}
            onClick={() => setShowCvPanel((v) => !v)}
          >
            <FaRobot /> Sugerencias CV (detectar lotes)
          </button>

          {showCvPanel && (
            <div className="plano-cv-panel">
              <p className="plano-cv-hint">
                Sube el plano: el CV detecta polígonos y los muestra en naranja. Agrégalos a la capa
                Lotes, completa número/área y créalos con el botón de borradores.
              </p>
              <ImageUploader
                proyectoId={proyectoId}
                tipoArchivo="PLANO_PROYECTO"
                allowDocuments={false}
                onUploadSuccess={handleCvUploadSuccess}
              />
              {cvStatus === 'processing' && (
                <div className="plano-cv-progress">
                  <div className="plano-cv-bar" style={{ width: `${cvPercent}%` }} />
                  <span>{cvMessage} ({cvPercent}%)</span>
                </div>
              )}
              {(cvStatus === 'done' || cvStatus === 'error') && (
                <p className={cvStatus === 'error' ? 'pipeline-modal__error' : 'plano-cv-hint'}>{cvMessage}</p>
              )}
              <ul className="plano-cv-list">
                {cvSuggestions.map((s) => (
                  <li key={s.idTemporal}>
                    <span>
                      {s.numeroDetectado || 'N/D'}
                      {s.areaDetectada ? ` · ${s.areaDetectada}` : ''}
                      {s.confianza != null && (
                        <span className={s.confianza < 60 ? 'plano-cv-low-conf' : 'plano-cv-conf'}>
                          {' '}({s.confianza.toFixed(0)}%)
                        </span>
                      )}
                    </span>
                    <button
                      type="button"
                      className="btn-primary btn-sm"
                      disabled={cvAddedIds.includes(s.idTemporal)}
                      onClick={() => addSuggestionAsDraft(s)}
                    >
                      {cvAddedIds.includes(s.idTemporal) ? 'Agregada ✓' : 'Agregar a Lotes'}
                    </button>
                  </li>
                ))}
              </ul>
            </div>
          )}

          <h3>Borradores ({drafts.length})</h3>
          <ul className="plano-draft-list">
            {drafts.map((d) => (
              <li key={d.id} className={d.id === selectedDraftId ? 'is-selected' : ''}>
                <button type="button" className="plano-draft-main" onClick={() => setSelectedDraftId(d.id)}>
                  {d.numeroLote ? `Lote ${d.numeroLote}` : `(${d.tipo}) sin número`} · {d.puntos.length} pts
                </button>
                <button type="button" className="btn-danger btn-sm" onClick={() => removeDraft(d.id)} title="Eliminar borrador">
                  <FaTrash />
                </button>
              </li>
            ))}
            {!drafts.length && <li className="plano-draft-empty">Dibuja un polígono para crear el primer lote.</li>}
          </ul>

          {selectedDraft && (
            <form className="plano-draft-form" onSubmit={(e) => e.preventDefault()}>
              <p className="plano-draft-kind">
                Tipo: {selectedDraft.tipo} · Área de dibujo: {shoelace(selectedDraft.puntos).toFixed(1)} unidades²
              </p>
              <label>
                Número de lote *
                <input value={selectedDraft.numeroLote} onChange={(e) => patchDraft(selectedDraft.id, { numeroLote: e.target.value })} placeholder="Ej. A-15" />
              </label>
              <label>
                Manzana
                <input value={selectedDraft.manzana} onChange={(e) => patchDraft(selectedDraft.id, { manzana: e.target.value })} />
              </label>
              <label>
                Área (m²) *
                <input type="number" min="0" step="any" value={selectedDraft.area} onChange={(e) => patchDraft(selectedDraft.id, { area: e.target.value })} />
              </label>
              <label>
                Precio base (opcional)
                <input type="number" min="0" step="any" value={selectedDraft.precioBase} onChange={(e) => patchDraft(selectedDraft.id, { precioBase: e.target.value })} />
              </label>
            </form>
          )}

          <button type="button" className="btn-primary plano-create-btn" onClick={handleCreateTerrenos} disabled={isCreating || !drafts.length}>
            <FaPlus /> {isCreating ? 'Creando…' : 'Crear terrenos desde borradores'}
          </button>
        </aside>
      </div>
    </div>
  );
};

export default PlanoEditor;
