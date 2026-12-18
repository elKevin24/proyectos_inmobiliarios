# PLAN COMPLETO: ARQUITECTURA VISUAL-FIRST HÍBRIDA
**Java (Core Business) + TypeScript/React (Visual Builders + Runtime)**
**Basado en: Sistema SaaS Multi-tenant Gestión Inmobiliaria v1.6.0-beta**

---

## 🎯 OBJETIVO
Transformar el sistema en una **plataforma visual-first** donde los admins de tenant configuran **sin código**:
- Pipeline comercial (Kanban) → Arrastar etapas, definir reglas, acciones
- Plano interactivo → Dibujar lotes, capas, estilos, herramientas
- Dashboards → Widgets arrastrables, datasources visuales
- Formularios/Entidades dinámicas → Campos custom, condicionales, validaciones
- Workflows/Automatizaciones → Nodos visuales trigger→acción

**Sin migrar el core Java.** Núcleo transaccional, multi-tenant, auditoría, amortización = intacto.

---

## 🏗️ ARQUITECTURA FINAL

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│                              JAVA BACKEND (Puerto 8080)                             │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐  ┌───────────────┐  │
│  │ Core Existente  │  │  Visual Config  │  │  Execution      │  │  Dynamic      │  │
│  │ (Intacto)       │  │  API (NUEVO)    │  │  Engines (NUEVO)│  │  Entity Reg.  │  │
│  │                 │  │                 │  │                 │  │  (NUEVO)      │  │
│  │ • Tenants       │  │ • CRUD          │  │ • PipelineEngine│  │ • Projections │  │
│  │ • Auth/JWT      │  │   visual_configs│  │ • PlanoEngine   │  │ • ByteBuddy   │  │
│  │ • Proyectos     │  │ • Validation    │  │ • DashboardEng. │  │ • JSONB store │  │
│  │ • Terrenos      │  │   (Zod→JSON     │  │ • FormEngine    │  │               │  │
│  │ • Transacciones │  │    Schema)      │  │ • WorkflowEng.  │  │               │  │
│  │ • Planes Pago   │  │ • OpenAPI 3.0   │  │                 │  │               │  │
│  │ • Auditoría     │  │                 │  │                 │  │               │  │
│  └────────┬────────┘  └────────┬────────┘  └────────┬────────┘  └───────┬───────┘  │
│           │                    │                    │                    │          │
│           └────────────────────┴────────────────────┴────────────────────┘          │
│                                    │                                                 │
│                         ┌──────────▼──────────┐                                     │
│                         │   POSTGRESQL 16     │                                     │
│                         │  • visual_configs   │  ← JSONB: Pipeline, Plano, Dashboard│
│                         │  • (todas tablas    │     Form, Workflow por tenant/key   │
│                         │    existentes)      │                                     │
│                         └─────────────────────┘                                     │
└─────────────────────────────────────────────────────────────────────────────────────┘
                                           │
                    ┌──────────────────────┼──────────────────────┐
                    ▼                      ▼                      ▼
         ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
         │ FRONTEND ACTUAL │    │ FRONTEND NUEVO: │    │  CV ENGINE      │
         │ (React 19 + JS) │    │ VISUAL BUILDERS │    │  (Python - OK)  │
         │                 │    │ (React 19 + TS) │    │                 │
         │ • Dashboard     │    │                 │    │ • /health       │
         │ • Proyectos     │    │ • PipelineBuilder│   │ • /extract-lots │
         │ • Terrenos      │    │   (React Flow)  │    │                 │
         │ • Clientes      │    │ • PlanoEditor   │    │                 │
         │ • Transacciones │    │   (Leaflet+Draw)│    │                 │
         │ • Reportes      │    │ • DashboardBuilder│   │                 │
         │                 │    │   (GridStack)   │    │                 │
         │                 │    │ • FormBuilder   │    │                 │
         │                 │    │   (RJSF+Zod)    │    │                 │
         │                 │    │ • WorkflowBuilder│   │                 │
         │                 │    │   (React Flow)  │    │                 │
         │                 │    │                 │    │                 │
         │                 │    │ RUNTIME VISUAL  │    │                 │
         │                 │    │ • KanbanBoard   │    │                 │
         │                 │    │   (dnd-kit)     │    │                 │
         │                 │    │ • PlanoViewer   │    │                 │
         │                 │    │ • DashboardRender│   │                 │
         │                 │    │ • DynamicForm   │    │                 │
         └─────────────────┘    └─────────────────┘    └─────────────────┘
                    │                      │                      │
                    └──────────────────────┴──────────────────────┘
                                           │
                              ┌────────────▼────────────┐
                              │   OPENAPI 3.0 SPEC      │
                              │   (SpringDoc → TS types)│
                              │   + ZOD SCHEMAS         │
                              │   (Source of Truth)     │
                              └─────────────────────────┘
```

---

## 📦 FASES DE IMPLEMENTACIÓN

### **FASE 0: FUNDACIÓN (Semana 1) - CRÍTICA**
| Task | Archivos | Esfuerzo |
|------|----------|----------|
| V13 Migration: `visual_configs` table | `src/main/resources/db/migration/V13__create_visual_configs_table.sql` | 2h |
| `VisualConfigEntity` + `VisualConfigRepository` | `domain/entity/VisualConfig.java`, `domain/repository/VisualConfigRepository.java` | 3h |
| `VisualConfigController` (CRUD + OpenAPI) | `interfaces/rest/VisualConfigController.java` | 4h |
| Zod Schemas (Source of Truth) | `packages/visual-config-schema/*.ts` | 6h |
| openapi-typescript setup + CI | `frontend-visual-builders/package.json`, `.github/workflows/api-types.yml` | 4h |
| **PipelineVisualConfig** DTO + Engine stub | `application/dto/visual/PipelineVisualConfig.java`, `domain/engine/PipelineEngine.java` | 6h |

**Entregable:** `GET/POST /api/v1/visual-config/pipeline/default` funciona + types TS generados.

---

### **FASE 1: PIPELINE BUILDER + KANBAN RUNTIME (Semanas 2-4) - ALTO IMPACTO**
#### 1.1 Backend
| Componente | Detalle |
|------------|---------|
| `PipelineVisualConfig` | Stages, transitions, actions (notify, task, webhook, updateField), rules (SpEL/JSONLogic) |
| `PipelineEngine` | `executeTransition(entityRef, from, to, config, ctx)` → valida, ejecuta actions, dispara workflow |
| `TransitionResult` | `{ success, newStage, executedActions[], errors[] }` |
| Integración con `ApartadoService`/`VentaService` | Mapear estados actuales → stages configurables |

#### 1.2 Frontend (Nueva app: `frontend-visual-builders`)
| Componente | Tech | Detalle |
|------------|------|---------|
| `PipelineBuilder` | React Flow | Nodos=stages, edges=transitions, panel lateral config |
| `StageNode` | React Flow + Radix UI | Drag handle, color picker, actions list, rules editor |
| `KanbanBoard` (Runtime) | @dnd-kit/core | Columnas desde config, cards=Terrenos/Cotizaciones/Apartados/Ventas |
| `KanbanCard` | Radix UI | Info clave, drag handle, quick actions, estado visual |
| `PipelineBuilderStore` | Zustand | Config + history (undo/redo), dirty tracking, auto-save |

#### 1.3 Integración
- Reemplazar `ApartadosList`/`VentasList` Kanban view → `KanbanBoard` dinámico
- Vendedor arrastra card → `POST /api/v1/visual-config/pipeline/execute` → `PipelineEngine`

---

### **FASE 2: PLANO EDITOR + VIEWER (Semanas 5-7) - DIFERENCIADOR**
#### 2.1 Backend
| Componente | Detalle |
|------------|---------|
| `PlanoVisualConfig` | Capas (base, lotes, manzanas, areas_comunes, vias), estilos por estado, herramientas permitidas, snap settings |
| `PlanoEngine` | `render(config, terrenos) → PlanoRenderData`, `validateGeometry(polygon, config)`, `calculateSnap(point, config)` |
| CV Engine Integration | Mapear `ExtractionResult.lotes[]` → sugerencias en `PlanoEditor` (auto-draw polygons) |

#### 2.2 Frontend
| Componente | Tech | Detalle |
|------------|------|---------|
| `PlanoEditor` | Leaflet + Leaflet-Geoman | Toolbar: Polígono, Rectángulo, Punto, Texto, Medir, Capas |
| `LayerManager` | Sidebar | Capas arrastrables, visibility, lock, estilo por capa |
| `StylePanel` | Radix UI | Color picker por estado, opacity, label template, línea/punto |
| `PlanoEditorStore` | Zustand | Config + historia + selección múltiple + clipboard |
| `PlanoViewer` (Runtime) | Leaflet | Read-only, tooltips, filtros por estado, búsqueda lote |

#### 2.3 Flujo CV → Editor
```
POST /proyectos/{id}/planos/analizar → SSE progreso → GET /estado/{tareaId}
      ↓
CV Engine devuelve lotes detectados (polígono + numero_lote + area + confianza)
      ↓
PlanoEditor muestra "Sugerencias CV" panel lateral → Admin arrastra a capa "Lotes" → Confirma
```

---

### **FASE 3: DASHBOARD BUILDER (Semanas 8-9) - VALOR INMEDIATO**
#### 3.1 Backend
| Componente | Detalle |
|------------|---------|
| `DashboardVisualConfig` | Grid layout (x,y,w,h), widgets[], datasources[] (SQL/REST/derived), refresh intervals |
| `DashboardEngine` | `resolveWidgets(config, tenantId) → WidgetData[]`, cache TTL por widget |

#### 3.2 Frontend
| Widget Types | Config UI |
|--------------|-----------|
| KPI Card | Métrica, filtro, formato, trend, color threshold |
| Chart (Recharts) | Tipo (bar/line/pie/area), ejes, series, tooltip, legend |
| Table | Columnas, sort, filter, pagination, row actions |
| Map (Leaflet) | Capa, clustering, popup template, filtros |
| List/Cards | Template, imagen, acciones, empty state |
| Custom | Componente React registrado por nombre |

| Builder | Tech |
|---------|------|
| `DashboardBuilder` | GridStack.js (drag/resize widgets) |
| `WidgetPalette` | Sidebar categorizado |
| `WidgetConfigPanel` | Form dinámico por widget type (RJSF) |
| `DashboardRenderer` | GridStack static, lazy load widgets |

---

### **FASE 4: FORM/ENTITY BUILDER (Semanas 10-13) - MÁS COMPLEJO**
#### 4.1 Backend
| Componente | Detalle |
|------------|---------|
| `FormVisualConfig` | JSON Schema + UI Schema (RJSF), condicionales (showIf), validaciones custom, default values, field groups |
| `DynamicEntityRegistry` | ByteBuddy genera `@Entity` projections en runtime, registra en `EntityManager`, crea repositorios `JpaRepository<DynamicEntity, Long>` |
| Storage | Tabla `dynamic_entity_data(tenant_id, entity_type, entity_id, data_jsonb, version)` |
| API | `GET/POST /api/v1/dynamic-entities/{entityType}` + OpenAPI dinámico |

#### 4.2 Frontend
| Componente | Tech |
|------------|------|
| `FormBuilder` | RJSF + Drag-drop field palette (izq) + Preview (der) |
| `FieldPalette` | Text, Number, Select, MultiSelect, Date, DateTime, File, Relation, Formula, RichText, Signature |
| `FieldConfigPanel` | Validaciones (Zod), condicionales (JSONLogic), UI hints (placeholder, help, grid span) |
| `DynamicForm` (Runtime) | RJSF + `api.d.ts` types → formulario tipado |

#### 4.3 Casos de uso inmediatos
- "Características Terreno" extendido (orientación, servicios, observaciones, ángulo esquina)
- "Datos Cliente Adicionales" por proyecto (preferencias, documentos, scoring)
- "Checklist Visita" configurable por fase

---

### **FASE 5: WORKFLOW BUILDER (Semanas 14-17) - AUTOMATIZACIÓN**
#### 5.1 Backend
| Componente | Detalle |
|------------|---------|
| `WorkflowVisualConfig` | Nodos: Trigger (stage_change, date_cron, webhook, manual, field_change) → Actions (notify, task, webhook, update_field, create_record, call_api) → Conditions (JSONLogic) |
| `WorkflowEngine` | Evaluación event-driven (Spring Events + @EventListener async), idempotency keys, retry/backoff, dead letter queue |

#### 5.2 Frontend
| Componente | Tech |
|------------|------|
| `WorkflowBuilder` | React Flow (nodos trigger/action/condition) |
| `NodePalette` | Triggers, Actions, Logic (IF/ELSE, SWITCH, DELAY) |
| `NodeConfigPanel` | Form específico por nodo type (RJSF) |
| `WorkflowRuntime` | Dashboard de ejecuciones, logs, replay, métricas |

#### 5.3 Triggers prioridad 1
1. `stage_change` (Pipeline) → Notificar cliente, crear tarea, actualizar campo
2. `date_cron` (Diario) → Vencimiento apartados, cuotas vencidas, reportes
3. `webhook` (MercadoPago) → Confirmar pago, actualizar plan, generar recibo

---

## 🗄️ BASE DE DATOS: MIGRACIONES NUEVAS

### **V13__create_visual_configs_table.sql**
```sql
CREATE TABLE visual_configs (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id),
    config_type VARCHAR(50) NOT NULL,  -- 'PIPELINE', 'PLANO', 'DASHBOARD', 'FORM', 'WORKFLOW'
    config_key VARCHAR(100) NOT NULL,  -- 'ventas-default', 'proyecto-123', 'cliente-form'
    config_json JSONB NOT NULL,
    version INT DEFAULT 1,
    is_active BOOLEAN DEFAULT TRUE,
    description VARCHAR(500),
    created_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW(),
    UNIQUE (tenant_id, config_type, config_key, version)
);
CREATE INDEX idx_visual_configs_tenant_type ON visual_configs(tenant_id, config_type);
CREATE INDEX idx_visual_configs_tenant_key ON visual_configs(tenant_id, config_type, config_key) WHERE is_active = TRUE;
```

### **V14__create_dynamic_entity_tables.sql** (Fase 4)
```sql
CREATE TABLE dynamic_entity_definitions (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id),
    entity_type VARCHAR(100) NOT NULL,  -- 'terreno_caracteristicas', 'cliente_preferencias'
    json_schema JSONB NOT NULL,
    ui_schema JSONB,
    ui_options JSONB,
    version INT DEFAULT 1,
    is_active BOOLEAN DEFAULT TRUE,
    created_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT NOW(),
    UNIQUE (tenant_id, entity_type, version)
);

CREATE TABLE dynamic_entity_data (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id),
    entity_type VARCHAR(100) NOT NULL,
    entity_id BIGINT NOT NULL,  -- ID de la entidad padre (terreno_id, cliente_id, etc.)
    data_jsonb JSONB NOT NULL,
    version INT DEFAULT 1,
    created_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW(),
    UNIQUE (tenant_id, entity_type, entity_id, version)
);
CREATE INDEX idx_dynamic_entity_data_lookup ON dynamic_entity_data(tenant_id, entity_type, entity_id);
```

### **V15__create_workflow_tables.sql** (Fase 5)
```sql
CREATE TABLE workflow_executions (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id),
    workflow_key VARCHAR(100) NOT NULL,
    trigger_type VARCHAR(50) NOT NULL,
    trigger_payload JSONB,
    status VARCHAR(20) NOT NULL,  -- 'PENDING', 'RUNNING', 'COMPLETED', 'FAILED', 'RETRYING'
    current_node VARCHAR(100),
    execution_log JSONB,  -- Array de steps ejecutados
    error_message TEXT,
    idempotency_key VARCHAR(100),
    started_at TIMESTAMP DEFAULT NOW(),
    completed_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT NOW()
);
CREATE INDEX idx_workflow_executions_tenant_status ON workflow_executions(tenant_id, status);
CREATE INDEX idx_workflow_executions_idempotency ON workflow_executions(idempotency_key) WHERE idempotency_key IS NOT NULL;
```

---

## 🔧 BACKEND: ARCHIVOS NUEVOS POR FASE

### **Fase 0: Fundación**
```
src/main/java/com/inmobiliaria/terrenos/
├── domain/
│   ├── entity/
│   │   └── VisualConfig.java
│   └── repository/
│       └── VisualConfigRepository.java
├── application/
│   ├── dto/visual/
│   │   ├── VisualConfigDto.java
│   │   ├── PipelineVisualConfig.java
│   │   ├── PlanoVisualConfig.java
│   │   ├── DashboardVisualConfig.java
│   │   ├── FormVisualConfig.java
│   │   └── WorkflowVisualConfig.java
│   ├── port/in/
│   │   ├── VisualConfigUseCase.java
│   │   ├── PipelineConfigUseCase.java
│   │   └── PipelineExecuteUseCase.java
│   ├── port/out/
│   │   └── VisualConfigRepositoryPort.java
│   └── service/visual/
│       ├── VisualConfigService.java
│       ├── PipelineConfigService.java
│       └── PipelineEngine.java
├── infrastructure/
│   └── config/
│       └── VisualConfigValidator.java  // everit-json-schema
└── interfaces/
    └── rest/
        └── VisualConfigController.java
```

### **Fase 1: Pipeline Engine**
```
domain/engine/PipelineEngine.java
application/service/visual/PipelineEngine.java
application/service/visual/PipelineTransitionExecutor.java
application/service/visual/ActionExecutors/ (NotificationExecutor, TaskExecutor, WebhookExecutor, FieldUpdateExecutor)
domain/event/StageChangedEvent.java
```

### **Fase 2: Plano Engine**
```
domain/engine/PlanoEngine.java
application/service/visual/PlanoEngine.java
application/service/visual/PlanoGeometryValidator.java
application/service/visual/PlanoSnapCalculator.java
application/dto/visual/PlanoRenderData.java
application/dto/visual/PlanoSnapResult.java
```

### **Fase 3: Dashboard Engine**
```
domain/engine/DashboardEngine.java
application/service/visual/DashboardEngine.java
application/service/visual/WidgetDataResolver.java
application/dto/visual/WidgetData.java
```

### **Fase 4: Dynamic Entity Registry**
```
domain/engine/DynamicEntityRegistry.java
infrastructure/dynamic/
  ├── ByteBuddyEntityGenerator.java
  ├── DynamicEntityRepositoryFactory.java
  ├── DynamicJpaRepository.java
  └── DynamicEntityProjection.java
application/service/visual/DynamicEntityService.java
```

### **Fase 5: Workflow Engine**
```
domain/engine/WorkflowEngine.java
application/service/visual/WorkflowEngine.java
application/service/visual/WorkflowExecutor.java
application/service/visual/nodes/ (TriggerNode, ActionNode, ConditionNode)
domain/event/WorkflowTriggerEvent.java
infrastructure/scheduler/WorkflowScheduler.java
```

---

## 🎨 FRONTEND: ESTRUCTURA NUEVA APP

```
frontend-visual-builders/
├── package.json
├── tsconfig.json
├── vite.config.ts
├── .env.example
├── src/
│   ├── main.tsx
│   ├── App.tsx
│   ├── routes.tsx
│   ├── types/
│   │   ├── api.d.ts              // GENERADO: openapi-typescript
│   │   └── visual-config.d.ts    // GENERADO: Zod → TS
│   ├── stores/
│   │   ├── authStore.ts
│   │   ├── pipelineBuilderStore.ts
│   │   ├── planoEditorStore.ts
│   │   ├── dashboardBuilderStore.ts
│   │   ├── formBuilderStore.ts
│   │   └── workflowBuilderStore.ts
│   ├── services/
│   │   ├── apiClient.ts          // openapi-fetch + Zod validation
│   │   ├── visualConfigService.ts
│   │   └── dynamicEntityService.ts
│   ├── components/
│   │   ├── ui/                   // Radix UI primitives + Tailwind
│   │   ├── visual/
│   │   │   ├── PipelineBuilder/
│   │   │   ├── PlanoEditor/
│   │   │   ├── DashboardBuilder/
│   │   │   ├── FormBuilder/
│   │   │   └── WorkflowBuilder/
│   │   └── runtime/
│   │       ├── KanbanBoard/
│   │       ├── PlanoViewer/
│   │       ├── DashboardRenderer/
│   │       ├── DynamicForm/
│   │       └── WorkflowMonitor/
│   ├── visual-builders/
│   │   ├── pipeline/
│   │   ├── plano/
│   │   ├── dashboard/
│   │   ├── form/
│   │   └── workflow/
│   ├── hooks/
│   │   ├── useVisualConfig.ts
│   │   ├── usePipeline.ts
│   │   ├── usePlano.ts
│   │   └── useDynamicForm.ts
│   └── utils/
│       ├── zodSchemas.ts         // Re-export desde packages/visual-config-schema
│       └── jsonLogic.ts          // Evaluación condiciones
├── packages/
│   └── visual-config-schema/
│       ├── pipeline.ts
│       ├── plano.ts
│       ├── dashboard.ts
│       ├── form.ts
│       └── workflow.ts
└── .github/
    └── workflows/
        └── api-types.yml         // Genera types en push backend
```

---

## 🛠 DEPENDENCIAS NUEVAS

### **Backend (pom.xml)**
```xml
<!-- Validación JSON Schema (Zod → JSON Schema) -->
<dependency>
    <groupId>com.github.everit-org.json-schema</groupId>
    <artifactId>org.everit.json.schema</artifactId>
    <version>1.17.2</version>
</dependency>

<!-- ByteBuddy para entidades dinámicas (Fase 4) -->
<dependency>
    <groupId>net.bytebuddy</groupId>
    <artifactId>byte-buddy</artifactId>
    <version>1.16.12</version>
</dependency>

<!-- JSONLogic para evaluación reglas/condiciones -->
<dependency>
    <groupId>com.github.jsog</groupId>
    <artifactId>json-logic-java</artifactId>
    <version>1.2.0</version>
</dependency>

<!-- Para Workflow Engine scheduling (Fase 5) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-quartz</artifactId>
</dependency>
```

### **Frontend (package.json)**
```json
{
  "dependencies": {
    "react": "^19.0.0",
    "react-dom": "^19.0.0",
    "react-router-dom": "^7.0.0",
    "zustand": "^5.0.0",
    "axios": "^1.7.0",
    
    // Visual Builders
    "reactflow": "^11.11.0",           // Pipeline, Workflow
    "@dnd-kit/core": "^6.1.0",         // Kanban, Form fields
    "@dnd-kit/sortable": "^8.0.0",
    "@dnd-kit/utilities": "^3.2.0",
    "leaflet": "^1.9.4",               // Plano
    "leaflet-geoman": "^2.13.0",       // Plano Editor
    "@react-leaflet/core": "^3.0.0",
    "react-leaflet": "^5.0.0",
    "gridstack": "^11.0.0",            // Dashboard
    "@rjsf/core": "^5.23.0",           // Dynamic Forms
    "@rjsf/validator-ajv8": "^5.23.0",
    "@rjsf/utils": "^5.23.0",
    
    // UI
    "@radix-ui/react-dialog": "^1.1.0",
    "@radix-ui/react-dropdown-menu": "^2.1.0",
    "@radix-ui/react-tabs": "^1.1.0",
    "@radix-ui/react-select": "^2.1.0",
    "@radix-ui/react-slider": "^1.2.0",
    "@radix-ui/react-color-picker": "^1.1.0",
    "class-variance-authority": "^0.7.0",
    "clsx": "^2.1.0",
    "tailwind-merge": "^2.5.0",
    
    // Validation & Types
    "zod": "^3.23.0",
    "json-logic-js": "^2.0.0",
    
    // API Client
    "openapi-fetch": "^0.13.0"
  },
  "devDependencies": {
    "@types/react": "^19.0.0",
    "@types/react-dom": "^19.0.0",
    "@types/leaflet": "^1.9.12",
    "@types/leaflet-geoman": "^2.4.0",
    "typescript": "^5.6.0",
    "vite": "^7.0.0",
    "tailwindcss": "^3.4.0",
    "postcss": "^8.4.0",
    "autoprefixer": "^10.4.0",
    "openapi-typescript": "^7.4.0",
    "@hookform/resolvers": "^3.9.0",
    "react-hook-form": "^7.53.0"
  }
}
```

---

## 🔄 CI/CD: GENERACIÓN AUTOMÁTICA DE TYPES

### **.github/workflows/api-types.yml**
```yaml
name: Generate API Types

on:
  workflow_dispatch:
  push:
    paths:
      - 'src/main/java/**/*Controller.java'
      - 'src/main/java/**/*Dto.java'
      - 'pom.xml'

jobs:
  generate-types:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      
      - name: Start Backend
        run: |
          ./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Dserver.port=8080" &
          sleep 30
          curl -f http://localhost:8080/actuator/health || exit 1
      
      - name: Generate Types
        run: |
          cd frontend-visual-builders
          npm ci
          npm run generate:api  # openapi-typescript http://localhost:8080/v3/api-docs -o src/types/api.d.ts
      
      - name: Commit Types
        run: |
          git config user.name "github-actions"
          git config user.email "actions@github.com"
          git add frontend-visual-builders/src/types/api.d.ts
          git diff --staged --quiet || git commit -m "chore: update API types [skip ci]"
          git push
```

### **frontend-visual-builders/package.json scripts**
```json
{
  "scripts": {
    "dev": "vite",
    "build": "tsc && vite build",
    "preview": "vite preview",
    "generate:api": "openapi-typescript http://localhost:8080/v3/api-docs -o src/types/api.d.ts",
    "generate:schemas": "ts-node scripts/generate-zod-types.ts",
    "typecheck": "tsc --noEmit",
    "lint": "eslint src --ext ts,tsx"
  }
}
```

---

## 📋 CRONOGRAMA RESUMIDO

| Semana | Fase | Entregable Clave | Valor Negocio |
|--------|------|------------------|---------------|
| 1 | **0: Fundación** | `visual_configs` API + Types TS + PipelineConfig stub | Base técnica lista |
| 2-4 | **1: Pipeline + Kanban** | Builder visual + Kanban runtime reemplaza listas estáticas | **Vendedores gestionan pipeline drag-drop** |
| 5-7 | **2: Plano Editor** | Dibujar lotes, capas, estilos + CV suggestions | **Plano interactivo real, no solo viewer** |
| 8-9 | **3: Dashboard Builder** | Widgets arrastrables, datasources visuales | **Gerentes arman sus dashboards sin dev** |
| 10-13 | **4: Form/Entity Builder** | Campos custom, entidades dinámicas | **Capturan datos únicos por tenant/proyecto** |
| 14-17 | **5: Workflow Builder** | Automatizaciones visuales trigger→acción | **Cero código para reglas de negocio** |

**Total: ~17 semanas (4-5 meses) para plataforma completa**

---

## ✅ CRITERIOS DE ACEPTACIÓN POR FASE

### **Fase 0**
- [ ] `POST /api/v1/visual-config/pipeline` crea config válida
- [ ] `GET /api/v1/visual-config/pipeline/default` retorna config
- [ ] `npm run generate:api` produce `api.d.ts` sin errores
- [ ] Zod schemas validan config entrante (400 si inválido)

### **Fase 1**
- [ ] Admin crea pipeline: 5 stages, 4 transitions, 2 actions por stage
- [ ] Vendedor ve Kanban con columnas del config
- [ ] Drag card DISPONIBLE→APARTADO ejecuta `PipelineEngine` → crea Apartado real
- [ ] Historial undo/redo en builder funciona
- [ ] Multi-tenant: Tenant A ve su pipeline, Tenant B ve el suyo

### **Fase 2**
- [ ] Admin dibuja 10 lotes en plano, asigna números, áreas
- [ ] Capas: Lotes, Áreas Comunes, Vías (visibilidad independiente)
- [ ] Estilos: Verde/Amarillo/Rojo por estado, labels configurables
- [ ] CV Engine sugiere 8 polígonos → Admin arrastra 5 a capa "Lotes" → Confirma
- [ ] Runtime `PlanoViewer` muestra tooltips, filtros, búsqueda

### **Fase 3**
- [ ] Admin arma dashboard: 3 KPIs, 2 Charts, 1 Tabla, 1 Mapa
- [ ] Widgets se redimensionan/mueven (GridStack)
- [ ] Datasources: "Ventas mes actual", "Terrenos por estado", "Cobranza pendiente"
- [ ] Refresh automático configurable por widget

### **Fase 4**
- [ ] Admin crea form "Características Terreno": 8 campos, 2 condicionales
- [ ] Se genera entidad dinámica + tabla + API REST
- [ ] `TerrenoDetail` muestra `DynamicForm` con campos custom
- [ ] Datos se guardan en `dynamic_entity_data` JSONB

### **Fase 5**
- [ ] Admin crea workflow: "Si Apartado vence en 2 días → Email cliente + Task vendedor"
- [ ] Scheduler ejecuta diario → Dispara workflows `date_cron`
- [ ] Dashboard de ejecuciones: logs, replay, métricas éxito/fallo

---

## 🚨 RIESGOS Y MITIGACIONES

| Riesgo | Probabilidad | Impacto | Mitigación |
|--------|--------------|---------|------------|
| **ByteBuddy complejo / classloading issues** | Alta | Alto | Fase 4 al final; empezar con proyecciones SQL nativas + JSONB, migrar a ByteBuddy solo si necesario |
| **Performance visual_configs JSONB** | Media | Medio | Índices GIN en `config_json`, cache Redis por tenant+type+key, paginación en listados |
| **OpenAPI types se desincronizan** | Baja | Alto | CI/CD obligatorio en push a main; tests de contrato en frontend |
| **React Flow / DnD Kit learning curve** | Media | Medio | Spike 2 días al inicio Fase 1; componente base reutilizable |
| **Leaflet-Geoman bugs en polígonos complejos** | Media | Medio | Validación geometría en `PlanoEngine` antes de persistir; tests E2E con planos reales |
| **Dynamic entities migración datos existentes** | Alta (Fase 4) | Alto | Script migración V14 → JSONB; feature flag por tenant |
| **Workflow engine escalabilidad** | Media (Fase 5) | Alto | Quartz + idempotency keys; dead letter queue; métricas Prometheus |

---

## 🎯 PRÓXIMO PASO INMEDIATO (HOY)

```bash
# 1. Crear migración V13
cat > src/main/resources/db/migration/V13__create_visual_configs_table.sql << 'EOF'
-- (contenido del plan arriba)
EOF

# 2. Crear VisualConfigEntity + Repository
# 3. Crear VisualConfigController (CRUD básico)
# 4. Ejecutar ./mvnw spring-boot:run
# 5. Verificar en Swagger UI: /api/v1/visual-config/*
# 6. En frontend-visual-builders: npm run generate:api
# 7. Verificar src/types/api.d.ts generado

# 8. Crear Zod schemas en packages/visual-config-schema/pipeline.ts
# 9. Empezar PipelineBuilder en React Flow
```

---

## 📌 DECISIONES TÉCNICAS CLAVE YA TOMADAS

1. **Java permanece** para core business (multi-tenant, transacciones, auditoría, amortización)
2. **TypeScript/React** para TODO lo visual (builders + runtime)
3. **visual_configs JSONB** = contrato único entre ambos mundos
4. **OpenAPI + Zod** = types + validación (source of truth = Zod schemas en `packages/visual-config-schema`)
4. **Fase 1 (Pipeline/Kanban) primero** = mayor ROI inmediato para ventas
5. **Entidades dinámicas vía JSONB + proyecciones** primero, ByteBuddy solo si performance lo requiere
6. **CV Engine Python intacto** → integra via suggestions en PlanoEditor

---

**¿Aprobado para empezar Fase 0 hoy?**
Si sí, genero: V13 migration, VisualConfigEntity, Repository, Controller, DTOs base, y config openapi-typescript.