import React, { useState } from "react"
import { cn } from "@/utils/cn"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { ChevronDown, Trash2, MoreVertical } from "lucide-react"
import { StageConfig } from "@/types/visual-config/pipeline"

interface StageListItemProps {
  stage: StageConfig
  index: number
  isSelected: boolean
  onSelect: () => void
  onUpdate: (updates: Partial<StageConfig>) => void
  onDelete: () => void
  canDelete: boolean
}

export function StageListItem({
  stage,
  index,
  isSelected,
  onSelect,
  onUpdate,
  onDelete,
  canDelete,
}: StageListItemProps) {
  const [expanded, setExpanded] = useState(false)

  return (
    <div
      className={cn(
        "rounded-lg border p-3 transition-all",
        isSelected ? "border-primary bg-primary/5" : "border-border hover:border-primary/50"
      )}
      onClick={onSelect}
    >
      <div className="flex items-start gap-3">
        <div
          className="w-3 h-3 rounded-full mt-1 flex-shrink-0"
          style={{ backgroundColor: stage.color }}
        />
        <div className="flex-1 min-w-0">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <span className="text-xs text-muted-foreground font-mono">{index}</span>
              <input
                type="text"
                value={stage.name}
                onChange={(e) => onUpdate({ name: e.target.value })}
                className="bg-transparent border-none focus:ring-0 py-0 px-1 text-sm font-medium w-full"
                placeholder="Nombre"
              />
              {stage.isInitial && <span className="text-xs px-1.5 py-0.5 bg-green-100 text-green-700 rounded">Inicial</span>}
              {stage.isFinal && <span className="text-xs px-1.5 py-0.5 bg-red-100 text-red-700 rounded">Final</span>}
            </div>
            <div className="flex items-center gap-1 opacity-0 group-hover:opacity-100 transition-opacity">
              <button
                className="p-1 text-muted-foreground hover:text-foreground transition-colors"
                onClick={(e) => { e.stopPropagation(); setExpanded(!expanded) }}
              >
                <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 9l-7 7-7-7" /></svg>
              </button>
              <button
                className="p-1 text-muted-foreground hover:text-foreground transition-colors"
                onClick={(e) => { e.stopPropagation() }}
                title="Color"
              >
                <div className="w-5 h-5 rounded border" style={{ backgroundColor: stage.color }} />
              </button>
              {canDelete && (
                <button
                  className="p-1 text-destructive hover:text-destructive transition-colors"
                  onClick={(e) => { e.stopPropagation() }}
                >
                  <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v10m4-10v10m-10-4h14" /></svg>
                </button>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}