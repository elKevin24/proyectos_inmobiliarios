import React from "react"
import { Handle, Position, NodeProps } from "reactflow"
import { cn } from "@/utils/cn"
import { ChevronRight, MoreVertical } from "lucide-react"
import { StageConfig } from "@/types/visual-config/pipeline"

interface StageNodeProps extends NodeProps {
  data: {
    stage: StageConfig
    onSelect: (id: string) => void
  }
}

export function StageNode({ data, selected, id }: StageNodeProps) {
  const { stage, onSelect } = data
  const isInitial = stage.isInitial
  const isFinal = stage.isFinal

  return (
    <div
      className={cn(
        "bg-card border rounded-xl shadow-sm transition-all min-w-[240px] max-w-[280px]",
        selected && "ring-2 ring-primary ring-offset-2",
        isInitial && "border-green-500/50 bg-green-50/50 dark:bg-green-900/20",
        isFinal && "border-red-500/50 bg-red-50/50 dark:bg-red-900/20"
      )}
      onClick={(e) => {
        e.stopPropagation()
        onSelect(id)
      }}
    >
      {/* Header */}
      <div className="flex items-center justify-between p-3 border-b border-border">
        <div className="flex items-center gap-2">
          <div
            className="w-3 h-3 rounded-full flex-shrink-0"
            style={{ backgroundColor: stage.color }}
          />
          <h3 className="font-medium text-sm truncate">{stage.name}</h3>
          {stage.isInitial && (
            <span className="text-xs px-1.5 py-0.5 bg-green-100 text-green-700 rounded-full">Inicial</span>
          )}
          {stage.isFinal && (
            <span className="text-xs px-1.5 py-0.5 bg-red-100 text-red-700 rounded-full">Final</span>
          )}
        </div>
        <button className="p-1 text-muted-foreground hover:text-foreground transition-colors" onClick={(e) => e.stopPropagation()}>
          <MoreVertical className="h-4 w-4" />
        </button>
      </div>

      {/* Content */}
      <div className="p-3 space-y-3">
        {/* WIP Limit */}
        {stage.wipLimit && (
          <div className="flex items-center justify-between text-xs text-muted-foreground">
            <span>Límite WIP</span>
            <span className="font-medium text-foreground">{stage.wipLimit}</span>
          </div>
        )}

        {/* Description */}
        {stage.description && (
          <div className="text-xs text-muted-foreground line-clamp-2">{stage.description}</div>
        )}

        {/* Stats placeholder */}
        <div className="flex items-center justify-between pt-2 border-t border-border">
          <span className="text-xs text-muted-foreground">0 cards</span>
          <span className="text-xs text-muted-foreground">$0</span>
        </div>
      </div>

      {/* Connection Handles */}
      <Handle
        type="target"
        position={Position.Left}
        className="w-2 h-2 bg-primary border-2 border-card"
        style={{ top: "50%" }}
      />
      <Handle
        type="source"
        position={Position.Right}
        className="w-2 h-2 bg-primary border-2 border-card"
        style={{ top: "50%" }}
      />
    </div>
  )
}

export default StageNode