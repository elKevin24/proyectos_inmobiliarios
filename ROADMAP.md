# 🗺️ Hoja de Ruta y Alcance - Sistema de Gestión Inmobiliaria SaaS

## 📋 Resumen Ejecutivo (Estado Actual)

- **Versión Actual:** `1.7.0-rc1` (Última actualización: `2026-11-11`)
- **Progreso del Core MVP + Hardening Producción:** ██████████ 99% *(implementación completa; pendiente únicamente verificación operativa en entorno Docker/Producción)*
- **Stack Real:** Java 25 + Spring Boot 4.1.0 + PostgreSQL 16 (Flyway `V1`–`V12`) + Redis 7 + React 19 (Vite 7 + Nginx) + CV Engine (Python FastAPI + OpenCV + Tesseract OCR)

### Módulos Core y Arquitectura Implementados (14/14 Backend + 30 Páginas Frontend)
- ✅ **Arquitectura Hexagonal y SOLID:** Puertos de entrada/salida (`application/port/in`, `application/port/out`), Strategy Pattern en amortizaciones (`AmortizacionFrancesaStrategy`, `AmortizacionLinealStrategy`, `MoraCalculator`), adaptadores desacoplados (`SpringExecutionContextAdapter`, `GeneradorPdfDocumentoAdapter`, `LocalFileStorageAdapter`), `GlobalExceptionHandler` polimórfico y guía `solid-architecture-guard`.
- ✅ **Optimización Multi-tenant y Soft Delete (`V11`, `V12`):** Aislamiento estricto `tenant_id` (`TenantContext` / `TenantFilter`), `@SQLRestriction("deleted = false")` unificado en `TenantBaseEntity`/`BaseEntity`, migración `V11` (índices compuestos multi-tenant para alta concurrencia) y migración `V12` (`deleted_at` consistente).
- ✅ **1. Autenticación y Multi-tenancy:** JWT + Refresh Token + RBAC granular (`CustomUserDetailsService`).
- ✅ **2. Gestión de Proyectos:** CRUD, estados, contadores desacoplados (`ProyectoContadorService`) y estadísticas.
- ✅ **3. Gestión de Fases:** CRUD por proyecto y métricas de avance.
- ✅ **4. Gestión de Terrenos/Lotes:** CRUD, cálculo automático `(base + ajuste) × multiplicador`, polígonos `JSONB` con índices GIN.
- ✅ **5. Clientes / CRM:** CRUD, validación RFC/CURP, estados de embudo e historial de conversión.
- ✅ **6. Cotizaciones:** Presupuestos con descuentos, vinculación a cliente y control de vigencia.
- ✅ **7. Apartados:** Reservas con anticipo, vencimiento automático (`ApartadoVencimientoScheduler`) y cancelación auditada.
- ✅ **8. Ventas:** Conversión desde apartado o directa, cálculo de comisiones y formas de pago.
- ✅ **9. Planes de Pago y Amortizaciones:** Tablas de amortización (Francés/Lineal), mora y estados de cuenta PDF.
- ✅ **10. Gestión de Pagos, Pasarela y Cobranza:** Registro, aplicación automática a cuotas, pasarela MercadoPago + webhooks y eliminación lógica.
- ✅ **11. Reportes y Dashboard:** KPIs ejecutivos, 4 gráficos interactivos (`recharts`), exportación a PDF (`jspdf`) y Excel (`xlsx`).
- ✅ **12. Gestión de Archivos:** Upload multipart, versionamiento automático (`v1, v2...`) y galería.
- ✅ **13. Plano Interactivo e Ingesta CV:** Visor Leaflet coloreado por estado + microservicio Python OpenCV/Tesseract con progreso vía **SSE**.
- ✅ **14. Auditoría y Cumplimiento:** Logs simples, logs críticos por AOP (valor anterior/nuevo) y archivado anual programado (`AuditArchiveScheduler`).
- ✅ **Fase 6 — Testing SSE y Testcontainers PostgreSQL 16:**
  - **6.1:** Cobertura completa de `PlanoIngestaController` (`PlanoIngestaIntegrationTest` con SSE asíncrono + mock `cv-engine`, `PlanoIngestaE2ETest`, `PlanoIngestaControllerTest`).
  - **6.2:** `PostgresTestContainerBase` (`postgres:16-alpine`, `@Testcontainers(disabledWithoutDocker = true)`) y `PostgresJsonbGinIntegrationTest` listos para CI/Docker (validan Flyway `V1`–`V12`, columnas `JSONB` e índices `GIN`).
- ✅ **Fase 9 — Preparación para Producción (Código e Infraestructura):**
  - **Contenedorización Frontend:** `frontend/Dockerfile` multi-stage + `frontend/nginx.conf` integrados en `docker-compose.yml`.
  - **Observabilidad (9.1):** Spring Boot Actuator (`/actuator/{health,info,metrics,prometheus}`), Micrometer Prometheus y logging estructurado JSON en `src/main/resources/logback-spring.xml` (perfil `prod` nativo con `tenantId` en MDC y stacktrace escapado; consola legible en `dev`/`test`/`default`).
  - **Performance y Caché (9.2):** `CacheConfig` (`RedisCacheManager` TTL 5 min con fallback `ConcurrentMapCacheManager` en `test`), servicio `redis:7-alpine` en `docker-compose.yml`, y suite de load testing `load-tests/k6-stress.js` (hasta 100 VUs concurrentes, SLO `p(95)<500ms` y error rate `<1%`).
  - **Seguridad en Producción (9.3):** CORS dinámico (`CORS_ALLOWED_ORIGINS`), Security Headers (CSP, HSTS, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`) en `SecurityConfig` y Nginx, y `RateLimitingFilter` (Token Bucket por `tenant_id`/IP).

---

## 🎯 Qué Queda Únicamente para Ejecución en Entorno Docker / Producción

Ver detalle operativo en [`ROADMAP_PENDING.md`](./ROADMAP_PENDING.md):

1. **Validación en Infraestructura Real (Docker / CI):**
   - Ejecutar la suite de integración contra **PostgreSQL 16 real (Testcontainers)** para validar queries nativas `JSONB`, índices `GIN` y migraciones Flyway `V1`–`V12` en BD real.
   - Ejecutar `k6 run load-tests/k6-stress.js` contra `docker compose up` y ajustar tuning de HikariCP / índices con `EXPLAIN ANALYZE` según métricas reales.
   - Validar flujo end-to-end contra el contenedor `cv-engine` (OpenCV + Tesseract), conexión efectiva a `redis:7-alpine`, scraping Prometheus y agregación de logs JSON (`SPRING_PROFILES_ACTIVE=prod`) en ELK/Loki.
   - Proveer secretos y variables productivas (`JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, credenciales SMTP/MercadoPago, TLS).

---

## 🚀 Evolución Futura (Backlog Post-MVP / SaaS Comercial)

Funcionalidades fuera del alcance del MVP actual, planificadas para la comercialización pública del SaaS:

### Evolución A — Funcionalidades de Negocio Extendidas
| # | Módulo | Detalle | Esfuerzo |
|---|--------|---------|----------|
| A.1 | Notificaciones por email | Confirmación de venta, recordatorio de pago, vencimiento de apartado (SMTP/SendGrid) | 1 semana |
| A.2 | Panel UI de Usuarios/Roles | Administración visual de empleados, roles y permisos dentro del tenant | 1 semana |
| A.3 | Mapa General Multi-Proyecto | Vista global en Leaflet con marcadores de todos los desarrollos de la inmobiliaria | 3 días |
| A.4 | Cron de Apartados Vencidos | Hardening y monitoreo operativo de `ApartadoVencimientoScheduler` en producción | 1 día |

### Evolución B — Escalabilidad Comercial SaaS
| # | Tarea | Detalle | Esfuerzo |
|---|-------|---------|----------|
| B.1 | Onboarding de Tenants | Wizard de primer uso: configurar empresa, logo y moneda | 1 semana |
| B.2 | Planes y Suscripciones | Tiers Free / Pro / Enterprise con límites de proyectos, lotes y usuarios | 2 semanas |
| B.3 | Pasarela de Facturación | Cobro recurrente con Stripe / MercadoPago | 1 semana |
| B.4 | API Pública y Webhooks | Eventos push (`venta.creada`, `pago.recibido`, `apartado.vencido`) | 1 semana |
| B.5 | Internacionalización (i18n) | Soporte multi-idioma (Español / Inglés) en React | 1 semana |

### Evolución C — Inteligencia de Negocio (IA)
| # | Tarea | Detalle | Esfuerzo |
|---|-------|---------|----------|
| C.1 | Predicción y Valuación | Sugerencia de precios por m² según velocidad de absorción y ubicación | 2 semanas |
| C.2 | OCR Especializado | Fine-tuning de detección de planos catastrales complejos | 2 semanas |

---

## 🤖 **NUEVA DIRECCIÓN ESTRATÉGICA: AI-AGENT-FIRST ARCHITECTURE**

> **Documentos maestros:**
> - [`VISUAL_FIRST_PLAN.md`](./VISUAL_FIRST_PLAN.md) — Arquitectura Visual-First (Builders + Runtime)
> - [`AI_AGENT_INFRASTRUCTURE_PLAN.md`](./AI_AGENT_INFRASTRUCTURE_PLAN.md) — Infraestructura para Agentes IA (NUEVO)
> - [`AUDIT_LOG_SQLITE_PLAN.md`](./AUDIT_LOG_SQLITE_PLAN.md) — Migración Auditoría a SQLite (NUEVO)

### Resumen de Cambios Arquitectónicos Mayores (v2.x)

| Área | Actual (v1.7) | Objetivo (v2.x) | Documento |
|------|---------------|-----------------|-----------|
| **UI/UX** | CRUD tradicional | **Visual Builders** (Pipeline, Plano, Dashboard, Form, Workflow) | `VISUAL_FIRST_PLAN.md` |
| **Auditoría** | 3 tablas PostgreSQL (`audit_log_*`) | **SQLite por tenant** (`/var/audit-logs/{tenant}/audit_YYYY_MM.db`) | `AUDIT_LOG_SQLITE_PLAN.md` |
| **Infra Agentes** | No existe | **MCP Servers, File-based events, Correlation IDs, Replay** | `AI_AGENT_INFRASTRUCTURE_PLAN.md` |
| **Contrato Datos** | OpenAPI 3.0 | **OpenAPI + Zod + JSON Schema + Protobuf** (source of truth) | `VISUAL_FIRST_PLAN.md` |
| **Observabilidad** | Logs JSON + Prometheus | **Structured Events + SQLite + DuckDB + Parquet** para agentes | `AI_AGENT_INFRASTRUCTURE_PLAN.md` |

### Fases v2.x (20 semanas / 5 meses)

| Fase | Entregable | Valor para Agentes IA |
|------|------------|----------------------|
| **0** | **Audit Log SQLite Migration** | Agents leen/escriben auditoría sin tocar PostgreSQL |
| **1** | **AI Agent Infrastructure** | MCP servers, event bus, correlation IDs, deterministic replay |
| **2** | **Visual Builders (Pipeline + Kanban)** | Agents generan/modifican pipelines via API + validan con Zod |
| **3** | **Visual Builders (Plano + Dashboard)** | Agents configuran mapas y dashboards via JSON schemas |
| **4** | **Form/Entity + Workflow Builders** | Agents crean entidades dinámicas y automatizaciones |
| **5** | **Agent-Native APIs** | `/api/v1/agents/*` endpoints optimizados para LLM function calling |

---

## Notas Arquitectónicas Clave (Actualizadas)

- **Multi-tenancy:** Validar siempre `tenant_id` mediante `TenantContext.getTenantId()` / `ExecutionContextPort` en todos los servicios y repositorios.
- **Soft Delete:** Nunca eliminar físicamente; usar siempre `deleted = true` (`@SQLRestriction("deleted = false")`) y `deleted_at`.
- **Inmutabilidad de Migraciones:** No modificar `V1` a `V12`; cualquier cambio de esquema requiere una nueva migración `V13+`.
- **🆕 Auditoría:** **Fuera de PostgreSQL**. SQLite por tenant en `/var/audit-logs/{tenant_id}/`. Rotación mensual. Agentes acceden via MCP/file.
- **🆕 Correlation ID:** Obligatorio en **todo request** (header `X-Correlation-ID` o generado). Propaga a logs, auditoría, CV Engine, webhooks.
- **🆕 AI-Agent Contracts:** Zod schemas = source of truth. OpenAPI generado desde Zod. Types TS/Java/Python generados en CI.
- **🆕 File-Based over RPC:** Para datos de alto volumen/solo append (auditoría, eventos, métricas) → archivos locales (SQLite, JSONL, Parquet).