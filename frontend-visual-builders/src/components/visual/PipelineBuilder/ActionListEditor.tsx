import React from "react"
import { Button } from "@/components/ui/button"
import { Plus } from "lucide-react"
import { ActionEditor } from "./ActionEditor"

interface ActionListEditorProps {
  actions: any[]
  onChange: (actions: any[]) => void
}

export function ActionListEditor({ actions, onChange }: { actions: any[]; onChange: (actions: any[]) => void }) {
  return (
    <div className="space-y-2">
      {actions.map((action, i) => (
        <ActionEditor
          key={action.id}
          action={action}
          index={i}
          onUpdate={(updated) => {
            const newActions = [...actions]
            newActions[i] = updated
            onChange(newActions)
          }}
          onDelete={() => onChange(actions.filter((_, idx) => idx !== i))}
        />
      ))}
      <Button variant="outline" size="sm" className="w-full" onClick={() => onChange([
        ...actions,
        { type: "NOTIFY", id: `action-${Date.now()}`, name: "Nueva acción", params: {}, order: actions.length, blocking: true, retryable: false, maxRetries: 3 }
      ])}>
        <svg className="h-4 w-4 mr-1" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" /></svg>
        Añadir acción
      </Button>
    </div>
  )
}