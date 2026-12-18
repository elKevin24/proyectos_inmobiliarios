import React, { useState, useCallback, useEffect } from "react"
import {
  ReactFlow,
  Node,
  Edge,
  addEdge,
  Connection,
  NodeTypes,
  EdgeTypes,
  useReactFlow,
  Background,
  Controls,
  MiniMap,
  Panel,
  Handle,
  Position,
  ConnectionMode,
  BackgroundVariant,
} from "reactflow"
import "reactflow/dist/style.css"
import { cn } from "@/utils/cn"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Separator } from "@/components/ui/separator"
import { Plus, Trash2, GripVertical, Settings, ArrowRight, ChevronDown, ChevronUp, X, Save, RotateCcw } from "lucide-react"
import { StageNode } from "./StageNode"
import { TransitionEdge } from "./TransitionEdge"
import { StageListItem } from "./StageListItem"
import { ActionListItem } from "./ActionListItem"
import { StagePropertiesPanel } from "./StagePropertiesPanel"
import { PipelineVisualConfig, StageConfig, TransitionConfig, ActionConfig } from "@/types/visual-config/pipeline"
import { usePipelineBuilderStore } from "@/stores/pipelineBuilderStore"

const initialStages: StageConfig[] = [
  { 
    id: "cotizacion", 
    name: "Cotización", 
    order: 0, 
    color: "#3B82F6", 
    isInitial: true, 
    isFinal: false,
    icon: "file-text",
    entryActions: [],
    exitActions: [],
    entryRules: [],
    exitRules: [],
    requiredFields: [],
    wipLimit: undefined,
    description: undefined
  },
  { 
    id: "apartado", 
    name: "Apartado", 
    order: 1, 
    color: "#F59E0B",
    isInitial: false,
    isFinal: false,
    icon: "calendar-clock",
    entryActions: [],
    exitActions: [],
    entryRules: [],
    exitRules: [],
    requiredFields: [],
    wipLimit: undefined,
    description: undefined
  },
  { 
    id: "venta", 
    name: "Venta", 
    order: 2, 
    color: "#22C55E", 
    isInitial: false,
    isFinal: true,
    icon: "check-circle",
    entryActions: [],
    exitActions: [],
    entryRules: [],
    exitRules: [],
    requiredFields: [],
    wipLimit: undefined,
    description: undefined
  },
]

const initialTransitions: TransitionConfig[] = [
  { 
    id: "c-a", 
    fromStage: "cotizacion", 
    toStage: "apartado", 
    label: "Apartar",
    actions: [],
    conditions: [],
    requiresConfirmation: false,
    confirmationMessage: undefined,
    style: "solid",
    icon: undefined
  },
  { 
    id: "a-v", 
    fromStage: "apartado", 
    toStage: "venta", 
    label: "Vender",
    actions: [],
    conditions: [],
    requiresConfirmation: false,
    confirmationMessage: undefined,
    style: "solid",
    icon: undefined
  },
]

const nodeTypes: NodeTypes = {
  stage: StageNode,
}

const edgeTypes: EdgeTypes = {
  transition: TransitionEdge,
}

export function PipelineBuilder() {
  const {
    config,
    setConfig,
    selectedNodeId,
    setSelectedNodeId,
    history,
    pushHistory,
    canUndo,
    canRedo,
    undo,
    redo,
    isDirty,
  } = usePipelineBuilderStore()

  const { fitView } = useReactFlow()

  const [stages, setStages] = useState<StageConfig[]>(config.stages || initialStages)
  const [transitions, setTransitions] = useState<TransitionConfig[]>(config.transitions || initialTransitions)
  const [globalActions, setGlobalActions] = useState<ActionConfig[]>(config.globalActions || [])
  const [uiConfig, setUiConfig] = useState(config.uiConfig)
  const [globalRules, setGlobalRules] = useState(config.globalRules || [])

  const nodes: Node[] = React.useMemo(() => {
    return stages.map((stage, index) => ({
      id: stage.id,
      type: "stage",
      position: { x: index * 280 + 50, y: 100 },
      data: { stage, onSelect: setSelectedNodeId },
    }))
  }, [stages, setSelectedNodeId])

  const edges: Edge[] = React.useMemo(() => {
    return transitions.map((t) => ({
      id: t.id,
      source: t.fromStage,
      target: t.toStage,
      type: "transition",
      label: t.label,
      data: t,
    }))
  }, [transitions])

  const onNodesChange = useCallback((changes: any[]) => {
    setStages((prev) => {
      return prev.map((stage) => {
        const change = changes.find((c) => c.id === stage.id && c.type === "position")
        if (change) return { ...stage, position: change.position }
        return stage
      })
    })
  }, [])

  const onEdgesChange = useCallback((changes: any[]) => {
  }, [])

  const onConnect = useCallback((connection: Connection) => {
    const newEdge: Edge = {
      id: `${connection.source}-${connection.target}-${Date.now()}`,
      source: connection.source!,
      target: connection.target!,
      type: "transition",
      label: "Nueva transición",
    }
    setTransitions((prev) => [
      ...prev,
      {
        id: newEdge.id,
        fromStage: connection.source!,
        toStage: connection.target!,
        label: "Nueva transición",
        requiresConfirmation: false,
        style: "solid",
      },
    ])
    pushHistory()
  }, [pushHistory])

  const addStage = useCallback(() => {
    const newStage: StageConfig = {
      id: `stage-${Date.now()}`,
      name: `Etapa ${stages.length + 1}`,
      order: stages.length,
      color: "#6B7280",
      isInitial: false,
      isFinal: false,
    }
    const updated = [...stages, newStage]
    setStages(updated)
    pushHistory()
  }, [stages, pushHistory])

  const updateStage = useCallback((stageId: string, updates: Partial<StageConfig>) => {
    setStages((prev) => prev.map((s) => (s.id === stageId ? { ...s, ...updates } : s)))
    pushHistory()
  }, [pushHistory])

  const deleteStage = useCallback((stageId: string) => {
    if (stages.length <= 2) return
    setStages((prev) => prev.filter((s) => s.id !== stageId))
    setTransitions((prev) => prev.filter((t) => t.fromStage !== stageId && t.toStage !== stageId))
    pushHistory()
  }, [stages.length, pushHistory])

  const addTransition = useCallback((fromStage: string, toStage: string) => {
    const newTransition: TransitionConfig = {
      id: `t-${Date.now()}`,
      fromStage,
      toStage,
      label: "Transición",
      requiresConfirmation: false,
      style: "solid",
    }
    setTransitions((prev) => [...prev, newTransition])
    pushHistory()
  }, [pushHistory])

  const deleteTransition = useCallback((transitionId: string) => {
    setTransitions((prev) => prev.filter((t) => t.id !== transitionId))
    pushHistory()
  }, [pushHistory])

  const handleSave = useCallback(() => {
    const newConfig: PipelineVisualConfig = {
      version: config.version + 1,
      stages,
      transitions,
      globalActions,
      uiConfig,
      globalRules,
    }
    setConfig(newConfig)
    pushHistory()
  }, [config.version, stages, transitions, globalActions, uiConfig, globalRules, setConfig, pushHistory])

  useEffect(() => {
    if (nodes.length > 0) {
      fitView({ duration: 500 })
    }
  }, [nodes, fitView])

  return (
    <div className="flex h-full w-full bg-background">
      <div className="w-96 flex flex-col border-r border-border bg-card">
        <div className="flex items-center justify-between p-4 border-b border-border">
          <div>
            <h2 className="text-lg font-semibold">Pipeline Builder</h2>
            <p className="text-sm text-muted-foreground">Configurar etapas y transiciones</p>
          </div>
          <div className="flex items-center gap-2">
            <button type="button" className="p-2 border border-input rounded hover:bg-accent transition-colors" onClick={undo} disabled={!canUndo} title="Deshacer">
              <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3 10h10a2 2 0 012 2v4a2 2 0 01-2 2H3" /></svg>
            </button>
            <button type="button" className="p-2 border border-input rounded hover:bg-accent transition-colors" onClick={redo} disabled={!canRedo} title="Rehacer">
              <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M21 10H3a2 2 0 01-2-2v-4a2 2 0 012-2h10" /></svg>
            </button>
            <button type="button" className={cn("p-2 border rounded transition-colors", isDirty ? "bg-primary text-primary-foreground border-primary" : "border-input hover:bg-accent")} onClick={handleSave} disabled={!isDirty}>
              <svg className="h-4 w-4 mr-1" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8 7H5a2 2 0 00-2 2v9a2 2 0 002 2h14a2 2 0 002-2V9a2 2 0 00-2-2h-3m-1 4l-3 3m0 0l-3-3m3 3V4" /></svg>
              Guardar
            </button>
          </div>
        </div>

        <div className="flex-1 overflow-y-auto p-4 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="font-medium">Etapas ({stages.length})</h3>
            <button type="button" className="border border-input rounded px-3 py-1.5 text-sm text-muted-foreground hover:text-foreground transition-colors" onClick={addStage}>
              <svg className="h-4 w-4 mr-1 inline" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" /></svg>
              Añadir
            </button>
          </div>

          <div className="space-y-2" role="list">
            {stages.map((stage, index) => (
              <StageListItem
                key={stage.id}
                stage={stage}
                index={index}
                isSelected={selectedNodeId === stage.id}
                onSelect={() => setSelectedNodeId(stage.id)}
                onUpdate={(updates) => updateStage(stage.id, updates)}
                onDelete={() => deleteStage(stage.id)}
                canDelete={stages.length > 2}
              />
            ))}
          </div>

          <div className="border-t border-border pt-4">
            <h3 className="font-medium mb-2">Acciones Globales</h3>
            <div className="space-y-2">
              {globalActions.map((action, i) => (
                <ActionListItem key={action.id} action={action} index={i} onDelete={() => {
                  setGlobalActions((prev) => prev.filter((_, idx) => idx !== i))
                  pushHistory()
                }} />
              ))}
              <button type="button" className="w-full border border-input rounded px-3 py-1.5 text-sm text-muted-foreground hover:text-foreground transition-colors" onClick={() => {
                setGlobalActions((prev) => [...prev, { type: "NOTIFY", id: `action-${Date.now()}`, name: "Nueva acción", params: {}, order: globalActions.length, blocking: true, retryable: false, maxRetries: 3 }])
                pushHistory()
              }}>
                <svg className="h-4 w-4 mr-1 inline" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" /></svg>
                Añadir acción global
              </button>
            </div>
          </div>
        </div>
      </div>

      <div className="flex-1 relative">
        <ReactFlow
          nodes={nodes}
          edges={edges}
          onNodesChange={onNodesChange}
          onEdgesChange={onEdgesChange}
          onConnect={onConnect}
          nodeTypes={nodeTypes}
          edgeTypes={edgeTypes}
          connectionMode={ConnectionMode.Strict}
          fitView={false}
          snapToGrid={true}
          snapGrid={[20, 20]}
        >
          <Background variant={BackgroundVariant.Dots} gap={20} />
          <Controls />
          <MiniMap nodeColor={(node) => (node.data as any)?.stage?.color || "#6B7280"} nodeStrokeColor={(node) => (node.data as any)?.stage?.color || "#6B7280"} />
          <Panel position="top-right">
            <div className="p-2 space-y-2">
              <button type="button" className="border border-input rounded px-3 py-1.5 text-sm text-muted-foreground hover:text-foreground transition-colors" onClick={() => fitView({ duration: 300 })}>
                Ajustar vista
              </button>
            </div>
          </Panel>
        </ReactFlow>

        {selectedNodeId && (
          <div className="absolute bottom-4 right-4 w-80 max-h-[60vh] overflow-y-auto bg-card border border-border rounded-lg shadow-lg p-4 animate-slide-in-from-bottom">
            <div className="flex items-center justify-between mb-4">
              <h3 className="font-medium">Propiedades de la Etapa</h3>
              <button type="button" className="p-1 text-muted-foreground hover:text-foreground transition-colors" onClick={() => setSelectedNodeId(null)}>
                <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" /></svg>
              </button>
            </div>
            <StagePropertiesPanel stage={stages.find((s) => s.id === selectedNodeId)!} onUpdate={(updates) => updateStage(selectedNodeId, updates)} />
          </div>
        )}
      </div>
    </div>
  )
}

export default PipelineBuilder