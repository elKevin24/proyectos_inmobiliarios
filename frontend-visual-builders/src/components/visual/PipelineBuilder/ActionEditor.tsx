import React from "react"
import { Button } from "@/components/ui/button"
import { Label } from "@/components/ui/label"
import { Input } from "@/components/ui/input"
import { Trash2 } from "lucide-react"
import { cn } from "@/utils/cn"

interface ActionEditorProps {
  action: any
  index: number
  onUpdate: (action: any) => void
  onDelete: () => void
}

export function ActionEditor({ action, index, onUpdate, onDelete }: { action: any; index: number; onUpdate: (action: any) => void; onDelete: () => void }) {
  return (
    <div className="border border-border rounded-lg p-3 space-y-2">
      <div className="flex items-center justify-between">
        <span className="text-xs font-medium text-muted-foreground">Acción #{index + 1}</span>
        <button
          className="p-1 text-destructive hover:text-destructive transition-colors"
          onClick={onDelete}
        >
          <svg className="h-3 w-3" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v10m4-10v10m-10-4h14" /></svg>
        </button>
      </div>
      <div className="grid grid-cols-2 gap-2">
        <div>
          <label className="text-xs block mb-1 text-muted-foreground">Tipo</label>
          <select
            value={action.type}
            onChange={(e) => onUpdate({ ...action, type: e.target.value })}
            className="text-xs border border-input rounded px-2 py-1 bg-background w-full"
          >
            <option value="NOTIFY">Notificar</option>
            <option value="CREATE_TASK">Crear Tarea</option>
            <option value="WEBHOOK">Webhook</option>
            <option value="UPDATE_FIELD">Actualizar Campo</option>
            <option value="CREATE_RECORD">Crear Registro</option>
            <option value="CALL_API">Llamar API</option>
            <option value="RUN_WORKFLOW">Ejecutar Workflow</option>
          </select>
        </div>
        <div>
          <label className="text-xs block mb-1 text-muted-foreground">Nombre</label>
          <input
            type="text"
            value={action.name}
            onChange={(e) => onUpdate({ ...action, name: e.target.value })}
            className="text-xs border border-input rounded px-2 py-1 w-full bg-background"
            placeholder="Nombre de la acción"
          />
        </div>
      </div>
      <div className="flex items-center gap-4">
        <label className="text-xs flex items-center gap-1">
          <input
            type="checkbox"
            checked={action.blocking}
            onChange={(e) => onUpdate({ ...action, blocking: e.target.checked })}
            className="rounded border-input"
          />
          Bloqueante
        </label>
        <label className="text-xs flex items-center gap-1">
          <input
            type="checkbox"
            checked={action.retryable}
            onChange={(e) => onUpdate({ ...action, retryable: e.target.checked })}
            className="rounded border-input"
          />
          Reintentable
        </label>
        {action.retryable && (
          <div>
            <label className="text-xs block mb-1 text-muted-foreground">Max Reintentos</label>
            <input
              type="number"
              min="0"
              value={action.maxRetries || 3}
              onChange={(e) => onUpdate({ ...action, maxRetries: parseInt(e.target.value) })}
              className="text-xs border border-input rounded px-2 py-1 w-20 bg-background"
            />
          </div>
        )}
      </div>
      <div>
        <label className="text-xs block mb-1 text-muted-foreground">Parámetros (JSON)</label>
        <textarea
          value={JSON.stringify(action.params || {}, null, 2)}
          onChange={(e) => {
            try {
              onUpdate({ ...action, params: JSON.parse(e.target.value) })
            } catch { }
          }}
          className="text-xs font-mono border border-input rounded p-2 bg-muted/50 min-h-[80px] w-full"
          placeholder='{"template": "email-template", "to": "{{cliente.email"}}'
        />
      </div>
      {action.conditions && (
        <div>
          <label className="text-xs block mb-1 text-muted-foreground">Condiciones (JSONLogic)</label>
          <textarea
            value={JSON.stringify(action.conditions, null, 2)}
            onChange={(e) => {
              try {
                onUpdate({ ...action, conditions: JSON.parse(e.target.value) })
              } catch { }
            }}
            className="text-xs font-mono border border-input rounded p-2 bg-muted/50 min-h-[60px] w-full"
          />
        </div>
      )}
    </div>
  )
}