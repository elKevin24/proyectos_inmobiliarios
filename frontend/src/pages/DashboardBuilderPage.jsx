import { useEffect, useState, useCallback } from 'react';
import toast from 'react-hot-toast';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  LineChart,
  Line,
  PieChart,
  Pie,
  AreaChart,
  Area,
  Cell,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  Legend,
} from 'recharts';
import { FaPlus, FaSave, FaSync, FaTrash, FaChartBar, FaEye, FaEdit } from 'react-icons/fa';
import visualConfigService from '../services/visualConfigService';

const CHART_COLORS = ['#3B82F6', '#22C55E', '#F59E0B', '#EF4444', '#8B5CF6', '#06B6D4'];

const WIDGET_TEMPLATES = [
  {
    type: 'kpi',
    label: 'Tarjeta KPI',
    w: 3,
    h: 2,
    dataSource: 'ventas-resumen',
    config: { valueKey: 'totalVentas', format: 'number', color: '#22C55E' },
  },
  {
    type: 'chart',
    label: 'Gráfico',
    w: 6,
    h: 4,
    dataSource: 'embudo-comercial',
    config: { chartType: 'bar', dataKey: 'count', nameKey: 'stage', seriesKey: 'series' },
  },
  {
    type: 'table',
    label: 'Tabla Proyectos',
    w: 12,
    h: 4,
    dataSource: 'proyectos-estadisticas',
    config: { rowsKey: 'rows', columns: ['nombre', 'totalTerrenos', 'disponibles', 'vendidos', 'porcentajeOcupacion'] },
  },
  {
    type: 'progress',
    label: 'Progreso',
    w: 4,
    h: 2,
    dataSource: 'ventas-resumen',
    config: { valueKey: 'tasaConversion', max: 100 },
  },
];

function WidgetRenderer({ widget, resolved }) {
  if (resolved?.error) {
    return <div style={{ color: '#dc2626', fontSize: '0.85rem' }}>{resolved.error}</div>;
  }

  const dataObj = resolved?.data && typeof resolved.data === 'object' ? resolved.data : {};
  const cfg = widget.config || {};

  if (widget.type === 'kpi') {
    const val = dataObj[cfg.valueKey || 'value'] ?? '--';
    const sub = cfg.subtitleKey ? dataObj[cfg.subtitleKey] : null;
    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: '0.25rem' }}>
        <div style={{ fontSize: '1.85rem', fontWeight: 700, color: cfg.color || '#3B82F6' }}>
          {String(val)}
          {cfg.suffix || ''}
        </div>
        {sub !== null && sub !== undefined && (
          <div style={{ fontSize: '0.8rem', opacity: 0.75 }}>
            {cfg.subtitleKey}: <strong>{String(sub)}</strong>
          </div>
        )}
      </div>
    );
  }

  if (widget.type === 'chart') {
    const series = Array.isArray(dataObj[cfg.seriesKey || 'series']) ? dataObj[cfg.seriesKey || 'series'] : [];
    const nameKey = cfg.nameKey || 'name';
    const dataKey = cfg.dataKey || 'value';
    const chartType = cfg.chartType || 'bar';

    if (series.length === 0) {
      return <div style={{ fontSize: '0.85rem', opacity: 0.65 }}>Sin datos de gráfico</div>;
    }

    return (
      <div style={{ width: '100%', height: 220 }}>
        <ResponsiveContainer width="100%" height="100%">
          {chartType === 'pie' ? (
            <PieChart>
              <Pie data={series} dataKey={dataKey} nameKey={nameKey} cx="50%" cy="50%" outerRadius="70%" label>
                {series.map((entry, idx) => (
                  <Cell key={idx} fill={entry.color || CHART_COLORS[idx % CHART_COLORS.length]} />
                ))}
              </Pie>
              <Tooltip />
              <Legend />
            </PieChart>
          ) : chartType === 'line' ? (
            <LineChart data={series}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey={nameKey} />
              <YAxis />
              <Tooltip />
              <Line type="monotone" dataKey={dataKey} stroke="#3B82F6" strokeWidth={2} />
            </LineChart>
          ) : chartType === 'area' ? (
            <AreaChart data={series}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey={nameKey} />
              <YAxis />
              <Tooltip />
              <Area type="monotone" dataKey={dataKey} stroke="#3B82F6" fill="#3B82F6" fillOpacity={0.25} />
            </AreaChart>
          ) : (
            <BarChart data={series}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey={nameKey} />
              <YAxis />
              <Tooltip />
              <Bar dataKey={dataKey} fill="#3B82F6" radius={[4, 4, 0, 0]} />
            </BarChart>
          )}
        </ResponsiveContainer>
      </div>
    );
  }

  if (widget.type === 'table') {
    const rows = Array.isArray(dataObj[cfg.rowsKey || 'rows']) ? dataObj[cfg.rowsKey || 'rows'] : [];
    const cols = Array.isArray(cfg.columns) ? cfg.columns : rows[0] ? Object.keys(rows[0]).slice(0, 6) : [];
    if (rows.length === 0) {
      return <div style={{ fontSize: '0.85rem', opacity: 0.65 }}>Sin registros</div>;
    }
    return (
      <div style={{ overflowX: 'auto' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '0.85rem' }}>
          <thead>
            <tr>
              {cols.map((c) => (
                <th key={c} style={{ textAlign: 'left', padding: '0.4rem', borderBottom: '1px solid var(--border-color, #e5e7eb)' }}>
                  {c}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows.map((r, i) => (
              <tr key={i}>
                {cols.map((c) => (
                  <td key={c} style={{ padding: '0.4rem', borderBottom: '1px solid var(--border-color, #f3f4f6)' }}>
                    {String(r[c] ?? '')}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    );
  }

  if (widget.type === 'progress') {
    const val = Number(dataObj[cfg.valueKey || 'value'] ?? 0);
    const max = Number(cfg.max ?? 100);
    const pct = Math.min(100, Math.max(0, max > 0 ? (val / max) * 100 : 0));
    return (
      <div>
        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', marginBottom: '0.35rem' }}>
          <span>Avance</span>
          <strong>{Math.round(pct)}%</strong>
        </div>
        <div style={{ height: 10, borderRadius: 999, background: '#e5e7eb', overflow: 'hidden' }}>
          <div style={{ width: `${pct}%`, height: '100%', background: '#3B82F6' }} />
        </div>
      </div>
    );
  }

  return <pre style={{ fontSize: '0.75rem', overflow: 'auto' }}>{JSON.stringify(resolved?.data ?? cfg, null, 2)}</pre>;
}

export default function DashboardBuilderPage() {
  const [config, setConfig] = useState(null);
  const [metrics, setMetrics] = useState([]);
  const [resolvedMap, setResolvedMap] = useState({});
  const [selectedId, setSelectedId] = useState(null);
  const [mode, setMode] = useState('builder');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const refreshData = useCallback(async (cfg) => {
    try {
      const res = cfg
        ? await visualConfigService.resolveDashboardPreview(cfg)
        : await visualConfigService.resolveDashboard('default');
      const map = {};
      for (const w of res.widgets || []) {
        map[w.widgetId] = w;
      }
      setResolvedMap(map);
    } catch {
      toast.error('No se pudieron resolver las métricas del dashboard');
    }
  }, []);

  useEffect(() => {
    let active = true;
    async function load() {
      setLoading(true);
      try {
        const [dto, metricList] = await Promise.all([
          visualConfigService.getDashboardDefault(),
          visualConfigService.listDashboardMetrics(),
        ]);
        if (!active) return;
        const parsed = visualConfigService.extractPipelineConfig(dto);
        setConfig(parsed);
        setMetrics(metricList);
        if (parsed) await refreshData(parsed);
      } catch {
        toast.error('Error cargando configuración del Dashboard');
      } finally {
        if (active) setLoading(false);
      }
    }
    load();
    return () => {
      active = false;
    };
  }, [refreshData]);

  const handleAddWidget = (tpl) => {
    if (!config) return;
    const newWidget = {
      id: `${tpl.type}_${Date.now().toString(36)}`,
      title: tpl.label,
      type: tpl.type,
      dataSource: tpl.dataSource,
      position: { x: 0, y: 0, w: tpl.w, h: tpl.h, minW: 2, minH: 2 },
      config: { ...tpl.config },
      refreshInterval: 60,
      exportable: true,
      mobileVisible: true,
    };
    const next = { ...config, widgets: [...(config.widgets || []), newWidget] };
    setConfig(next);
    setSelectedId(newWidget.id);
    refreshData(next);
  };

  const handleUpdateWidget = (id, patch) => {
    const next = {
      ...config,
      widgets: (config.widgets || []).map((w) => (w.id === id ? { ...w, ...patch } : w)),
    };
    setConfig(next);
  };

  const handleRemoveWidget = (id) => {
    if ((config.widgets || []).length <= 1) {
      toast.error('Debe quedar al menos un widget');
      return;
    }
    const next = {
      ...config,
      widgets: config.widgets.filter((w) => w.id !== id),
    };
    setConfig(next);
    if (selectedId === id) setSelectedId(null);
  };

  const handleSave = async () => {
    if (!config) return;
    setSaving(true);
    try {
      await visualConfigService.saveDashboardConfig('default', config);
      toast.success('Dashboard guardado');
      await refreshData(config);
    } catch {
      toast.error('Error al guardar el Dashboard');
    } finally {
      setSaving(false);
    }
  };

  if (loading || !config) {
    return <div style={{ padding: '2rem' }}>Cargando Dashboard Builder...</div>;
  }

  const selectedWidget = (config.widgets || []).find((w) => w.id === selectedId);

  return (
    <div style={{ padding: '1.25rem', display: 'flex', flexDirection: 'column', gap: '1rem' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.75rem' }}>
        <div>
          <h1 style={{ margin: 0, fontSize: '1.35rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <FaChartBar /> {config.global?.title || 'Dashboard Builder'}
          </h1>
          <small style={{ opacity: 0.75 }}>Configuración visual multi-tenant (Fase 3)</small>
        </div>

        <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
          <button type="button" className="btn btn-secondary" onClick={() => setMode(mode === 'builder' ? 'runtime' : 'builder')}>
            {mode === 'builder' ? <><FaEye /> Vista Runtime</> : <><FaEdit /> Modo Builder</>}
          </button>
          <button type="button" className="btn btn-secondary" onClick={() => refreshData(config)}>
            <FaSync /> Actualizar
          </button>
          {mode === 'builder' && (
            <button type="button" className="btn btn-primary" onClick={handleSave} disabled={saving}>
              <FaSave /> {saving ? 'Guardando...' : 'Guardar'}
            </button>
          )}
        </div>
      </div>

      {mode === 'builder' && (
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.5rem', padding: '0.75rem', borderRadius: 8, border: '1px solid var(--border-color, #e5e7eb)', background: 'var(--card-bg, #fff)' }}>
          <span style={{ fontSize: '0.85rem', fontWeight: 600, alignSelf: 'center', marginRight: '0.5rem' }}>Agregar widget:</span>
          {WIDGET_TEMPLATES.map((tpl) => (
            <button key={tpl.type} type="button" className="btn btn-secondary" onClick={() => handleAddWidget(tpl)}>
              <FaPlus /> {tpl.label}
            </button>
          ))}
        </div>
      )}

      <div style={{ display: 'flex', gap: '1rem', alignItems: 'flex-start' }}>
        <div style={{ flex: 1, display: 'grid', gridTemplateColumns: 'repeat(12, minmax(0, 1fr))', gap: '0.75rem' }}>
          {(config.widgets || []).map((widget) => {
            const span = Math.min(12, Math.max(2, widget.position?.w || 4));
            const isSelected = mode === 'builder' && widget.id === selectedId;
            return (
              <div
                key={widget.id}
                onClick={() => mode === 'builder' && setSelectedId(widget.id)}
                style={{
                  gridColumn: `span ${span} / span ${span}`,
                  border: isSelected ? '2px solid #3B82F6' : '1px solid var(--border-color, #e5e7eb)',
                  borderRadius: 8,
                  padding: '0.85rem',
                  background: 'var(--card-bg, #fff)',
                  cursor: mode === 'builder' ? 'pointer' : 'default',
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.6rem' }}>
                  <strong style={{ fontSize: '0.95rem' }}>{widget.title}</strong>
                  {mode === 'builder' && (
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        handleRemoveWidget(widget.id);
                      }}
                      style={{ border: 'none', background: 'transparent', color: '#dc2626', cursor: 'pointer' }}
                      aria-label={`Eliminar ${widget.title}`}
                    >
                      <FaTrash />
                    </button>
                  )}
                </div>
                <WidgetRenderer widget={widget} resolved={resolvedMap[widget.id]} />
              </div>
            );
          })}
        </div>

        {mode === 'builder' && selectedWidget && (
          <aside style={{ width: 280, border: '1px solid var(--border-color, #e5e7eb)', borderRadius: 8, padding: '0.9rem', background: 'var(--card-bg, #fff)', display: 'flex', flexDirection: 'column', gap: '0.65rem' }}>
            <strong style={{ fontSize: '0.9rem' }}>Propiedades ({selectedWidget.type})</strong>

            <label style={{ fontSize: '0.8rem', display: 'flex', flexDirection: 'column', gap: '0.2rem' }}>
              Título
              <input
                type="text"
                value={selectedWidget.title}
                onChange={(e) => handleUpdateWidget(selectedWidget.id, { title: e.target.value })}
              />
            </label>

            <label style={{ fontSize: '0.8rem', display: 'flex', flexDirection: 'column', gap: '0.2rem' }}>
              Datasource Seguro
              <select
                value={selectedWidget.dataSource || ''}
                onChange={(e) => {
                  const next = {
                    ...config,
                    widgets: config.widgets.map((w) =>
                      w.id === selectedWidget.id ? { ...w, dataSource: e.target.value || undefined } : w
                    ),
                  };
                  setConfig(next);
                  refreshData(next);
                }}
              >
                <option value="">-- Sin datasource --</option>
                {metrics.map((m) => (
                  <option key={m.id} value={m.id}>
                    {m.name} ({m.id})
                  </option>
                ))}
              </select>
            </label>

            <label style={{ fontSize: '0.8rem', display: 'flex', flexDirection: 'column', gap: '0.2rem' }}>
              Ancho (columnas 2-12)
              <input
                type="number"
                min={2}
                max={12}
                value={selectedWidget.position?.w || 4}
                onChange={(e) =>
                  handleUpdateWidget(selectedWidget.id, {
                    position: {
                      ...(selectedWidget.position || { x: 0, y: 0, h: 3 }),
                      w: Math.min(12, Math.max(2, parseInt(e.target.value, 10) || 4)),
                    },
                  })
                }
              />
            </label>

            {selectedWidget.type === 'chart' && (
              <label style={{ fontSize: '0.8rem', display: 'flex', flexDirection: 'column', gap: '0.2rem' }}>
                Tipo de Gráfico
                <select
                  value={selectedWidget.config?.chartType || 'bar'}
                  onChange={(e) =>
                    handleUpdateWidget(selectedWidget.id, {
                      config: { ...(selectedWidget.config || {}), chartType: e.target.value },
                    })
                  }
                >
                  <option value="bar">Barras</option>
                  <option value="line">Líneas</option>
                  <option value="area">Área</option>
                  <option value="pie">Pastel</option>
                </select>
              </label>
            )}
          </aside>
        )}
      </div>
    </div>
  );
}
