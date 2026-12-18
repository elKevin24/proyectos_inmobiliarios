import React from "react"
import { Button } from "@/components/ui/button"
import { Trash2 } from "lucide-react"
import { ActionConfig } from "@/types/visual-config/pipeline"

interface ActionListItemProps {
  action: ActionConfig
  index: number
  onDelete: () => void
}

export function ActionListItem({ action, index, onDelete }: { action: any; index: number; onDelete: () => void }) {
  return (
    <div className="flex items-center justify-between p-2 bg-muted/50 rounded-lg">
      <div className="flex items-center gap-2">
        <span className="text-xs text-muted-foreground">{index + 1}</span>
        <span className="text-sm font-medium capitalize">{action.type.toLowerCase().replace("_", " ")}</span>
        <span className="text-xs text-muted-foreground">{action.name}</span>
        {action.blocking && <span className="text-xs px-1.5 py-0.5 bg-amber-100 text-amber-700 rounded">Bloqueante</span>}
      </div>
      <button
        className="p-1 text-destructive hover:text-destructive transition-colors"
        onClick={onDelete}
      >
        <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v10m4-10v10m-10-4h14" /></svg>
      </button>
    </div>
  )
}