import React from "react"
import { BaseEdge, EdgeLabelRenderer, EdgeProps, getSmoothStepPath } from "reactflow"
import { TransitionConfig } from "@/types/visual-config/pipeline"

interface TransitionEdgeProps extends EdgeProps {
  data?: TransitionConfig
}

export function TransitionEdge({
  id,
  sourceX,
  sourceY,
  targetX,
  targetY,
  sourcePosition,
  targetPosition,
  data,
  style,
  markerEnd,
}: TransitionEdgeProps) {
  const transition = data
  const isDashed = transition?.style === "dashed"
  const isDotted = transition?.style === "dotted"

  const [edgePath, labelX, labelY] = getSmoothStepPath({
    sourceX,
    sourceY,
    sourcePosition,
    targetX,
    targetY,
    targetPosition,
  })

  return (
    <>
      <BaseEdge
        id={id}
        path={edgePath}
        markerEnd={markerEnd}
        style={{
          ...style,
          stroke: "#6B7280",
          strokeWidth: 2,
          strokeDasharray: isDashed ? "5,5" : isDotted ? "2,4" : "none",
        }}
      />
      {transition?.label && (
        <EdgeLabelRenderer>
          <div
            style={{
              position: "absolute",
              transform: `translate(-50%, -50%) translate(${labelX}px,${labelY}px)`,
              pointerEvents: "all",
            }}
            className="rounded bg-white px-1.5 py-0.5 text-[11px] font-medium text-gray-600 shadow"
          >
            {transition.label}
          </div>
        </EdgeLabelRenderer>
      )}
    </>
  )
}
