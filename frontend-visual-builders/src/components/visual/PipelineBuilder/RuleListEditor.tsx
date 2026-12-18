import React from "react"
import { Button } from "@/components/ui/button"
import { Plus } from "lucide-react"
import { RuleEditor } from "./RuleEditor"

interface RuleListEditorProps {
  rules: any[]
  onChange: (rules: any[]) => void
}

export function RuleListEditor({ rules, onChange }: { rules: any[]; onChange: (rules: any[]) => void }) {
  return (
    <div className="space-y-2">
      {rules.map((rule, i) => (
        <RuleEditor
          key={rule.id}
          rule={rule}
          index={i}
          onUpdate={(updated) => {
            const newRules = [...rules]
            newRules[i] = updated
            onChange(newRules)
          }}
          onDelete={() => onChange(rules.filter((_, idx) => idx !== i))}
        />
      ))}
      <button
        type="button"
        className="w-full border border-input rounded px-3 py-1.5 text-sm text-muted-foreground hover:text-foreground transition-colors"
        onClick={() => onChange([
          ...rules,
          { id: `rule-${Date.now()}`, description: "Nueva regla", expression: {}, errorMessage: "Validación fallida", severity: "ERROR" }
        ])}
      >
        <svg className="h-4 w-4 mr-1 inline" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" /></svg>
        Añadir regla
      </button>
    </div>
  )
}