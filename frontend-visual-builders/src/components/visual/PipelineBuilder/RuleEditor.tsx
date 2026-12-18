import React from "react"
import { Button } from "@/components/ui/button"
import { Label } from "@/components/ui/label"
import { Input } from "@/components/ui/input"
import { Trash2 } from "lucide-react"
import { cn } from "@/utils/cn"

interface RuleEditorProps {
  rule: any
  index: number
  onUpdate: (rule: any) => void
  onDelete: () => void
}

export function RuleEditor({ rule, index, onUpdate, onDelete }: { rule: any; index: number; onUpdate: (rule: any) => void; onDelete: () => void }) {
  return (
    <div className="border border-border rounded-lg p-3 space-y-2">
      <div className="flex items-center justify-between">
        <span className="text-xs font-medium text-muted-foreground">Regla #{index + 1}</span>
        <button
          className="p-1 text-destructive hover:text-destructive transition-colors"
          onClick={onDelete}
        >
          <svg className="h-3 w-3" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v10m4-10v10m-10-4h14" /></svg>
        </button>
      </div>
      <div className="grid grid-cols-2 gap-2">
        <div>
          <label className="text-xs block mb-1 text-muted-foreground">ID</label>
          <input
            type="text"
            value={rule.id}
            onChange={(e) => onUpdate({ ...rule, id: e.target.value })}
            className="text-xs border border-input rounded px-2 py-1 bg-background w-full"
          />
        </div>
        <div>
          <label className="text-xs block mb-1 text-muted-foreground">Severidad</label>
          <select
            value={rule.severity || "ERROR"}
            onChange={(e) => onUpdate({ ...rule, severity: e.target.value })}
            className="text-xs border border-input rounded px-2 py-1 bg-background w-full"
          >
            <option value="ERROR">Error</option>
            <option value="WARNING">Advertencia</option>
            <option value="INFO">Info</option>
          </select>
        </div>
      </div>
      <div>
        <label className="text-xs block mb-1 text-muted-foreground">Descripción</label>
        <input
          type="text"
          value={rule.description || ""}
          onChange={(e) => onUpdate({ ...rule, description: e.target.value })}
          className="text-xs border border-input rounded px-2 py-1 bg-background w-full"
          placeholder="Descripción de la regla"
        />
      </div>
      <div>
        <label className="text-xs block mb-1 text-muted-foreground">Expresión JSONLogic</label>
        <textarea
          value={JSON.stringify(rule.expression || {}, null, 2)}
          onChange={(e) => {
            try {
              onUpdate({ ...rule, expression: JSON.parse(e.target.value) })
            } catch { }
          }}
          className="text-xs font-mono border border-input rounded p-2 bg-muted/50 min-h-[60px] w-full"
          placeholder='{"var": "entity.montoApartado"}'
        />
      </div>
      <div>
        <label className="text-xs block mb-1 text-muted-foreground">Mensaje de Error</label>
        <input
          type="text"
          value={rule.errorMessage || ""}
          onChange={(e) => onUpdate({ ...rule, errorMessage: e.target.value })}
          className="text-xs border border-input rounded px-2 py-1 bg-background w-full"
          placeholder="Mensaje al fallar la validación"
        />
      </div>
    </div>
  )
}