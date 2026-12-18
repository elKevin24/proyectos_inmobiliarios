import { useState } from "react"
import { PipelineBuilder } from "./components/visual/PipelineBuilder"
import { PlanoEditor } from "./components/visual/PlanoEditor"
import { PlanoViewer } from "./components/visual/PlanoViewer"
import { DashboardBuilder } from "./components/visual/DashboardBuilder"
import { DashboardRenderer } from "./components/visual/DashboardRenderer"
import { cn } from "./utils/cn"
import "./App.css"

type BuilderView = "pipeline" | "plano-editor" | "plano-viewer" | "dashboard-builder" | "dashboard-renderer"

const VIEWS: { id: BuilderView; label: string }[] = [
  { id: "pipeline", label: "Pipeline Builder" },
  { id: "plano-editor", label: "Plano Editor" },
  { id: "plano-viewer", label: "Plano Viewer" },
  { id: "dashboard-builder", label: "Dashboard Builder" },
  { id: "dashboard-renderer", label: "Dashboard Runtime" },
]

function App() {
  const [activeView, setActiveView] = useState<BuilderView>("dashboard-builder")

  return (
    <div className="flex h-screen w-screen flex-col bg-background">
      <header className="flex items-center justify-between border-b bg-card px-4 py-2 shrink-0">
        <span className="text-sm font-bold tracking-tight">Visual Builders Studio</span>
        <nav className="flex items-center gap-1">
          {VIEWS.map((view) => (
            <button
              key={view.id}
              type="button"
              onClick={() => setActiveView(view.id)}
              className={cn(
                "px-3 py-1.5 rounded-md text-xs font-medium transition-colors",
                activeView === view.id
                  ? "bg-primary text-primary-foreground"
                  : "text-muted-foreground hover:bg-muted hover:text-foreground"
              )}
            >
              {view.label}
            </button>
          ))}
        </nav>
      </header>

      <div className="flex-1 min-h-0">
        {activeView === "pipeline" && <PipelineBuilder />}
        {activeView === "plano-editor" && <PlanoEditor />}
        {activeView === "plano-viewer" && <PlanoViewer />}
        {activeView === "dashboard-builder" && <DashboardBuilder />}
        {activeView === "dashboard-renderer" && <DashboardRenderer />}
      </div>
    </div>
  )
}

export default App
