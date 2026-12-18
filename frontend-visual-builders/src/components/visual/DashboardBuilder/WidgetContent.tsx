import React from "react"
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
} from "recharts"
import { AlertCircle, TrendingUp } from "lucide-react"
import { PlanoViewer } from "@/components/visual/PlanoViewer"
import type { ResolvedWidgetData, WidgetConfig } from "@/types/visual-config/dashboard"

const CHART_COLORS = ["#3B82F6", "#22C55E", "#F59E0B", "#EF4444", "#8B5CF6", "#06B6D4"]

interface WidgetContentProps {
  widget: WidgetConfig
  resolved?: ResolvedWidgetData
}

export const WidgetContent: React.FC<WidgetContentProps> = ({ widget, resolved }) => {
  if (resolved?.error) {
    return (
      <div className="flex h-full items-center justify-center gap-2 text-xs text-destructive p-2">
        <AlertCircle className="h-4 w-4 shrink-0" />
        <span>{resolved.error}</span>
      </div>
    )
  }

  const dataObj = (resolved?.data && typeof resolved.data === "object"
    ? resolved.data
    : {}) as Record<string, unknown>
  const cfg = (widget.config ?? {}) as Record<string, unknown>

  switch (widget.type) {
    case "kpi": {
      const valueKey = String(cfg.valueKey ?? "value")
      const subtitleKey = cfg.subtitleKey ? String(cfg.subtitleKey) : null
      const suffix = cfg.suffix ? String(cfg.suffix) : ""
      const color = String(cfg.color ?? "#3B82F6")
      const rawValue = dataObj[valueKey] ?? "--"
      const subtitleVal = subtitleKey ? dataObj[subtitleKey] : null

      return (
        <div className="flex h-full flex-col justify-between p-1">
          <div className="flex items-center justify-between">
            <span className="text-3xl font-bold tracking-tight" style={{ color }}>
              {String(rawValue)}
              {suffix}
            </span>
            <TrendingUp className="h-5 w-5 text-muted-foreground" />
          </div>
          {subtitleVal !== null && subtitleVal !== undefined && (
            <div className="text-xs text-muted-foreground">
              {subtitleKey}: <span className="font-medium text-foreground">{String(subtitleVal)}</span>
            </div>
          )}
        </div>
      )
    }

    case "chart": {
      const chartType = String(cfg.chartType ?? "bar")
      const seriesKey = String(cfg.seriesKey ?? "series")
      const nameKey = String(cfg.nameKey ?? "name")
      const dataKey = String(cfg.dataKey ?? "value")
      const rawSeries = Array.isArray(dataObj[seriesKey]) ? (dataObj[seriesKey] as Record<string, unknown>[]) : []

      if (rawSeries.length === 0) {
        return <div className="flex h-full items-center justify-center text-xs text-muted-foreground">Sin datos de gráfico</div>
      }

      return (
        <div className="h-full w-full min-h-[140px]">
          <ResponsiveContainer width="100%" height="100%">
            {chartType === "pie" ? (
              <PieChart>
                <Pie data={rawSeries} dataKey={dataKey} nameKey={nameKey} cx="50%" cy="50%" outerRadius="70%" label>
                  {rawSeries.map((entry, idx) => (
                    <Cell
                      key={`cell-${idx}`}
                      fill={typeof entry.color === "string" ? entry.color : CHART_COLORS[idx % CHART_COLORS.length]}
                    />
                  ))}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            ) : chartType === "line" ? (
              <LineChart data={rawSeries}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey={nameKey} tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Line type="monotone" dataKey={dataKey} stroke="#3B82F6" strokeWidth={2} />
              </LineChart>
            ) : chartType === "area" ? (
              <AreaChart data={rawSeries}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey={nameKey} tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Area type="monotone" dataKey={dataKey} stroke="#3B82F6" fill="#3B82F6" fillOpacity={0.25} />
              </AreaChart>
            ) : (
              <BarChart data={rawSeries}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey={nameKey} tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey={dataKey} fill="#3B82F6" radius={[4, 4, 0, 0]} />
              </BarChart>
            )}
          </ResponsiveContainer>
        </div>
      )
    }

    case "table": {
      const rowsKey = String(cfg.rowsKey ?? "rows")
      const rows = Array.isArray(dataObj[rowsKey]) ? (dataObj[rowsKey] as Record<string, unknown>[]) : []
      const configuredCols = Array.isArray(cfg.columns) ? (cfg.columns as string[]) : null
      const columns = configuredCols ?? (rows[0] ? Object.keys(rows[0]).slice(0, 6) : [])

      if (rows.length === 0) {
        return <div className="flex h-full items-center justify-center text-xs text-muted-foreground">Sin registros</div>
      }

      return (
        <div className="h-full overflow-auto">
          <table className="w-full text-left text-xs border-collapse">
            <thead className="sticky top-0 bg-muted">
              <tr>
                {columns.map((col) => (
                  <th key={col} className="px-2 py-1.5 font-semibold border-b">
                    {col}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.map((row, idx) => (
                <tr key={idx} className="border-b last:border-b-0 hover:bg-muted/40">
                  {columns.map((col) => (
                    <td key={col} className="px-2 py-1.5 truncate max-w-[160px]">
                      {String(row[col] ?? "")}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )
    }

    case "map":
      return (
        <div className="h-full w-full min-h-[160px] rounded overflow-hidden">
          <PlanoViewer className="h-full w-full" />
        </div>
      )

    case "progress": {
      const value = Number(dataObj[String(cfg.valueKey ?? "value")] ?? 0)
      const max = Number(cfg.max ?? 100)
      const pct = Math.min(100, Math.max(0, max > 0 ? (value / max) * 100 : 0))
      return (
        <div className="flex h-full flex-col justify-center gap-2">
          <div className="flex justify-between text-xs font-medium">
            <span>Progreso</span>
            <span>{Math.round(pct)}%</span>
          </div>
          <div className="h-2.5 w-full rounded-full bg-muted overflow-hidden">
            <div className="h-full bg-primary transition-all" style={{ width: `${pct}%` }} />
          </div>
        </div>
      )
    }

    case "list": {
      const items = Array.isArray(dataObj.items) ? (dataObj.items as Record<string, unknown>[]) : []
      return (
        <div className="h-full overflow-auto flex flex-col gap-1.5">
          {items.length === 0 ? (
            <span className="text-xs text-muted-foreground">Lista vacía</span>
          ) : (
            items.map((item, idx) => (
              <div key={idx} className="rounded border p-2 text-xs">
                {String(item.title ?? item.name ?? JSON.stringify(item))}
              </div>
            ))
          )}
        </div>
      )
    }

    default:
      return (
        <pre className="text-[11px] overflow-auto p-1 text-muted-foreground">
          {JSON.stringify(resolved?.data ?? cfg, null, 2)}
        </pre>
      )
  }
}
