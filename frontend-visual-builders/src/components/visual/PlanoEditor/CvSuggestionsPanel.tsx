import React from "react"
import { Sparkles, Check, X } from "lucide-react"
import { Button } from "@/components/ui/button"
import { usePlanoEditorStore } from "@/stores/planoEditorStore"

export const CvSuggestionsPanel: React.FC = () => {
  const { cvSuggestions, acceptCvSuggestion, dismissCvSuggestion } = usePlanoEditorStore()

  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        <Sparkles className="h-3.5 w-3.5 text-amber-500" />
        Sugerencias CV ({cvSuggestions.length})
      </div>

      {cvSuggestions.length === 0 ? (
        <p className="text-xs text-muted-foreground">
          No hay lotes detectados pendientes de revisar.
        </p>
      ) : (
        <div className="flex flex-col gap-1.5">
          {cvSuggestions.map((sug) => (
            <div
              key={sug.id}
              className="flex items-center justify-between gap-2 p-2 rounded border bg-card text-xs"
            >
              <div className="min-w-0">
                <div className="font-medium truncate">
                  Lote {sug.numeroLote}
                  {sug.manzana ? ` (Mz ${sug.manzana})` : ""}
                </div>
                <div className="text-[11px] text-muted-foreground">
                  {sug.area ? `${sug.area} m² · ` : ""}
                  Confianza {Math.round(sug.confianza * 100)}%
                </div>
              </div>
              <div className="flex items-center gap-1 shrink-0">
                <Button
                  type="button"
                  size="sm"
                  variant="ghost"
                  className="h-6 w-6 p-0 text-green-600"
                  onClick={() => acceptCvSuggestion(sug.id)}
                  aria-label={`Aceptar lote ${sug.numeroLote}`}
                >
                  <Check className="h-3.5 w-3.5" />
                </Button>
                <Button
                  type="button"
                  size="sm"
                  variant="ghost"
                  className="h-6 w-6 p-0 text-destructive"
                  onClick={() => dismissCvSuggestion(sug.id)}
                  aria-label={`Descartar lote ${sug.numeroLote}`}
                >
                  <X className="h-3.5 w-3.5" />
                </Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
