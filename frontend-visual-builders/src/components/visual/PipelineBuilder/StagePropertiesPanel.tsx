import React from "react"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { StageConfig } from "@/types/visual-config/pipeline"
import { ActionListEditor } from "./ActionListEditor"
import { RuleListEditor } from "./RuleListEditor"

interface StagePropertiesPanelProps {
  stage: any
  onUpdate: (updates: any) => void
}

export function StagePropertiesPanel({ stage, onUpdate }: { stage: any; onUpdate: (updates: any) => void }) {
  return (
    <div className="space-y-4">
      <div className="border border-border rounded-lg p-4 space-y-3">
        <h3 className="font-medium text-sm">Configuración Básica</h3>
        <div className="space-y-3">
          <div>
            <label className="text-xs block mb-1 text-muted-foreground">Nombre</label>
            <input
              type="text"
              value={stage.name}
              onChange={(e) => onUpdate({ name: e.target.value })}
              className="text-sm border border-input rounded px-2 py-1 w-full bg-background"
            />
          </div>
          <div>
            <label className="text-xs block mb-1 text-muted-foreground">Color</label>
            <input
              type="color"
              value={stage.color}
              onChange={(e) => onUpdate({ color: e.target.value })}
              className="h-8 w-20 p-1 border border-input rounded bg-background"
            />
          </div>
          <div className="grid grid-cols-2 gap-2">
            <div>
              <label className="text-xs block mb-1 text-muted-foreground">Icono</label>
              <input
                type="text"
                value={stage.icon || ""}
                onChange={(e) => onUpdate({ icon: e.target.value })}
                placeholder="ej: file-text"
                className="text-xs border border-input rounded px-2 py-1 w-full bg-background"
              />
            </div>
            <div>
              <label className="text-xs block mb-1 text-muted-foreground">WIP Limit</label>
              <input
                type="number"
                min="0"
                value={stage.wipLimit || ""}
                onChange={(e) => onUpdate({ wipLimit: e.target.value ? parseInt(e.target.value) : undefined })}
                className="text-xs border border-input rounded px-2 py-1 w-full bg-background"
              />
            </div>
          </div>
          <div className="flex items-center gap-4">
            <label className="text-xs flex items-center gap-1">
              <input
                type="checkbox"
                checked={stage.isInitial}
                onChange={(e) => onUpdate({ isInitial: e.target.checked })}
                className="rounded border-input"
              />
              Inicial
            </label>
            <label className="text-xs flex items-center gap-1 ml-4">
              <input
                type="checkbox"
                checked={stage.isFinal}
                onChange={(e) => onUpdate({ isFinal: e.target.checked })}
                className="rounded border-input"
              />
              Final
            </label>
          </div>
        </div>
      </div>

      <div className="border border-border rounded-lg p-4 space-y-3">
        <h3 className="font-medium text-sm">Acciones de Entrada</h3>
        <ActionListEditor
          actions={stage.entryActions || []}
          onChange={(actions) => onUpdate({ entryActions: actions })}
        />
      </div>

      <div className="border border-border rounded-lg p-4 space-y-3">
        <h3 className="font-medium text-sm">Acciones de Salida</h3>
        <ActionListEditor
          actions={stage.exitActions || []}
          onChange={(actions) => onUpdate({ exitActions: actions })}
        />
      </div>

      <div className="border border-border rounded-lg p-4 space-y-3">
        <h3 className="font-medium text-sm">Reglas de Validación</h3>
        <RuleListEditor
          rules={stage.entryRules || []}
          onChange={(rules) => onUpdate({ entryRules: rules })}
        />
      </div>
    </div>
  )
}