import { useState, useEffect, useMemo } from 'react';
import { MapContainer, ImageOverlay, Polygon, Circle, CircleMarker, Tooltip, useMap } from 'react-leaflet';
import { circleRadius } from '../utils/planoCoordinates';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import '../styles/PlanoViewer.css';

// Componente para ajustar el bounds del mapa
function SetBounds({ bounds }) {
  const map = useMap();
  useEffect(() => {
    if (bounds) {
      map.fitBounds(bounds);
    }
  }, [map, bounds]);
  return null;
}

const FALLBACK_COLORS = {
  DISPONIBLE: '#27ae60',
  VENDIDO: '#e74c3c',
  APARTADO: '#f39c12',
  RESERVADO: '#3498db',
};
const FALLBACK_LEGEND = [
  ['DISPONIBLE', 'Disponible'],
  ['APARTADO', 'Apartado'],
  ['VENDIDO', 'Vendido'],
  ['RESERVADO', 'Reservado'],
];

/** Normaliza las coordenadas del terreno a posiciones Leaflet [[lat,lng],...]. */
function toPositions(terreno) {
  const coords = terreno.coordenadas;
  if (Array.isArray(coords)) return coords;
  if (coords?.puntos?.length) return coords.puntos.map((p) => [p.y, p.x]);
  return [];
}

function renderLabelTemplate(template, terreno) {
  return template
    .replaceAll('{{numeroLote}}', terreno.numeroLote || terreno.numero || '')
    .replaceAll('{{manzana}}', terreno.manzana || '')
    .replaceAll('{{area}}', terreno.area ?? '')
    .replaceAll('{{estado}}', terreno.estado || '');
}

/**
 * Runtime del plano (Fase 2): respeta la configuración visual si se pasa
 * por prop `config` (estilos por estado, capa "lotes" visible, labels).
 * Sin config conserva el comportamiento histórico (colores por defecto).
 */
function PlanoViewer({ imageUrl, terrenos = [], onTerrenoClick, config = null }) {
  const [imageBounds, setImageBounds] = useState(null);
  const [imageLoaded, setImageLoaded] = useState(false);

  useEffect(() => {
    if (imageUrl) {
      const img = new Image();
      img.onload = () => {
        const aspectRatio = img.width / img.height;
        const height = 100;
        const width = height * aspectRatio;
        const bounds = [
          [-height / 2, -width / 2],
          [height / 2, width / 2]
        ];
        setImageBounds(bounds);
        setImageLoaded(true);
      };
      img.src = imageUrl;
    }
  }, [imageUrl]);

  const lotesLayer = useMemo(
    () => config?.layers?.find((l) => l.id === 'lotes' || l.dataSource === 'terrenos'),
    [config],
  );
  const lotesVisible = !lotesLayer || lotesLayer.visible !== false;

  const resolveStyle = (estado) => {
    const fallback = FALLBACK_COLORS[estado] || '#95a5a6';
    const style = config?.stateStyles?.[estado];
    if (!style) {
      return { color: fallback, fillColor: fallback, fillOpacity: 0.3, opacity: 1, weight: 2 };
    }
    return {
      color: style.strokeColor || style.fillColor || fallback,
      fillColor: style.fillColor || fallback,
      fillOpacity: style.fillOpacity ?? 0.3,
      opacity: style.strokeOpacity ?? 1,
      weight: style.strokeWidth ?? 2,
    };
  };

  const labelFor = (terreno) => {
    const style = config?.stateStyles?.[terreno.estado];
    if (style && style.showLabel === false) return null;
    if (lotesLayer && lotesLayer.showLabels === false) return null;
    if (lotesLayer?.labelTemplate) return renderLabelTemplate(lotesLayer.labelTemplate, terreno);
    const numero = terreno.numeroLote || terreno.numero;
    return numero ? `Lote ${numero}` : null;
  };

  const legendItems = useMemo(() => {
    const entries = config?.stateStyles ? Object.entries(config.stateStyles) : [];
    if (!entries.length) return FALLBACK_LEGEND.map(([estado, label]) => [FALLBACK_COLORS[estado], label]);
    return entries.map(([estado, style]) => [
      style.fillColor || FALLBACK_COLORS[estado] || '#95a5a6',
      estado.charAt(0) + estado.slice(1).toLowerCase(),
    ]);
  }, [config]);

  if (!imageUrl || !imageLoaded || !imageBounds) {
    return (
      <div className="plano-viewer-empty">
        <p>No hay plano disponible</p>
      </div>
    );
  }

  return (
    <div className="plano-viewer">
      <MapContainer
        center={[0, 0]}
        zoom={1}
        crs={L.CRS.Simple}
        style={{ height: '600px', width: '100%', backgroundColor: '#f5f5f5' }}
      >
        <SetBounds bounds={imageBounds} />

        <ImageOverlay url={imageUrl} bounds={imageBounds} opacity={1} />

        {lotesVisible && terrenos.map((terreno) => {
          const positions = toPositions(terreno);
          if (!positions.length) return null;
          const label = labelFor(terreno);
          const pathOptions = resolveStyle(terreno.estado);
          const onClick = () => onTerrenoClick && onTerrenoClick(terreno);

          if (terreno.coordenadas?.tipo === 'circulo' && positions.length >= 2) {
            return (
              <Circle
                key={terreno.id}
                center={positions[0]}
                radius={circleRadius(terreno.coordenadas.puntos)}
                pathOptions={pathOptions}
                eventHandlers={{ click: onClick }}
              >
                {label && <Tooltip direction="center">{label}</Tooltip>}
              </Circle>
            );
          }
          if (terreno.coordenadas?.tipo === 'punto' || positions.length === 1) {
            return (
              <CircleMarker
                key={terreno.id}
                center={positions[0]}
                radius={8}
                pathOptions={pathOptions}
                eventHandlers={{ click: onClick }}
              >
                {label && <Tooltip direction="center">{label}</Tooltip>}
              </CircleMarker>
            );
          }
          if (positions.length < 3) return null;
          return (
            <Polygon
              key={terreno.id}
              positions={positions}
              pathOptions={pathOptions}
              eventHandlers={{ click: onClick }}
            >
              {label && <Tooltip direction="center" sticky={false}>{label}</Tooltip>}
            </Polygon>
          );
        })}
      </MapContainer>

      <div className="plano-legend">
        <h4>Estado de Terrenos</h4>
        <div className="legend-items">
          {legendItems.map(([color, label]) => (
            <div className="legend-item" key={label}>
              <span className="legend-color" style={{ backgroundColor: color }}></span>
              {label}
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

export default PlanoViewer;
