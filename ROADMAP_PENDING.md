# Roadmap Pendiente - Siguientes Fases y Verificación Operativa

## Resumen

**Fecha:** 2026-11-11
**Estado:** Core MVP, Arquitectura SOLID Hexagonal, Fase 6.1 y artefactos de Fase 9 completados en código
**Versión actual:** `1.7.0-rc1`
**Alcance pendiente:** Únicamente validación de infraestructura en **entorno Docker/Producción** y backlog **Post-MVP**

---

## ✅ COMPLETADO en Repositorio

### Refactoring SOLID Hexagonal y Optimización Multi-tenant (`V11`, `V12`)
- **Arquitectura Hexagonal:** Segregación de casos de uso (`application/port/in/*`) y puertos de salida (`ExecutionContextPort`, `FileStoragePort`, `GeneradorPdfDocumentoPort`, `PaymentGatewayPort`).
- **Patrones de Dominio:** `AmortizacionCalculatorStrategy` (`AmortizacionFrancesaStrategy`, `AmortizacionLinealStrategy`), `MoraCalculator`, `ProyectoContadorService` y manejo polimórfico en `GlobalExceptionHandler`.
- **Multi-tenancy y Soft Delete:** Índices compuestos de alto rendimiento en `V11__add_multitenant_composite_indexes.sql`, columna `deleted_at` consistente en `V12__add_deleted_at_to_entities.sql` y `@SQLRestriction("deleted = false")` en entidades base.
- **Gobernanza:** Skill [`solid-architecture-guard`](.agents/skills/solid-architecture-guard/SKILL.md) integrado.

### Fase 6 — Testing SSE y Preparación Testcontainers
- **6.1 PlanoIngestaController + SSE (✅ Implementado):**
  - `PlanoIngestaIntegrationTest` (flujo asíncrono `POST /analizar` -> `SseEmitter` `GET /estado/{tareaId}` -> `POST /confirmar` con mock de `RestTemplate` hacia `cv-engine` y aislamiento multi-tenant).
  - Cobertura complementaria en `PlanoIngestaControllerTest` y `PlanoIngestaE2ETest`.
- **6.2 Testcontainers PostgreSQL 16 (✅ Listo para CI/Docker):**
  - `PostgresTestContainerBase` (`postgres:16-alpine`, `@Testcontainers(disabledWithoutDocker = true)`) habilita Flyway `V1`–`V12` y `hibernate.ddl-auto=validate` sobre PostgreSQL real.
  - `PostgresJsonbGinIntegrationTest` (`@Tag("postgres")`) valida migraciones `V1`–`V12`, columnas `JSONB` (`coordenadas_plano`, `poligono`, `caracteristicas`), índices `GIN` y operadores nativos (`@>`, `->>`).
  - *Nota operativa:* se omite automáticamente cuando no hay daemon Docker local; se ejecuta en CI/Docker (`.github/workflows/backend-ci.yml`).

### Fase 9 — Producción y Observabilidad (Implementado en Código)
| Bloque | Artefacto / Implementación | Estado |
|--------|----------------------------|--------|
| **9.1 Actuator & Prometheus** | `spring-boot-starter-actuator` + `micrometer-registry-prometheus`, `/actuator/{health,info,metrics,prometheus}` en `application.yml` y `SecurityConfig` | ✅ Implementado |
| **9.1 Logging JSON Estructurado** | `src/main/resources/logback-spring.xml` (`dev`/`test`/`default` legible; `prod` JSON por línea con Logback nativo, `tenantId` MDC y stacktrace escapado) | ✅ Implementado |
| **9.2 Frontend Nginx en Docker** | `frontend/Dockerfile` multi-stage, `frontend/nginx.conf` (gzip, proxy `/api/` y `/actuator/`, headers) y servicio `frontend` en `docker-compose.yml` | ✅ Implementado |
| **9.2 Caché Redis** | `CacheConfig` (`RedisCacheManager` TTL 5 min + fallback `ConcurrentMapCacheManager`), servicio `redis:7-alpine` en `docker-compose.yml` y config en `application.yml` | ✅ Implementado *(pendiente verificación de hit-ratio en runtime Docker)* |
| **9.2 Load Testing k6** | Suite [`load-tests/k6-stress.js`](load-tests/k6-stress.js) (stages hasta 100 VUs, flujo login -> proyectos -> terrenos -> dashboard, thresholds `p(95)<500` y `rate<0.01`) + [`load-tests/README.md`](load-tests/README.md) | ✅ Implementado *(pendiente ejecución contra stack Docker)* |
| **9.3 CORS Dinámico** | `app.cors.allowed-origins` (`CORS_ALLOWED_ORIGINS`) inyectado en `SecurityConfig.corsConfigurationSource()` | ✅ Implementado |
| **9.3 Security Headers** | CSP, HSTS, `X-Frame-Options: SAMEORIGIN`, `X-Content-Type-Options` y `Referrer-Policy` en `SecurityConfig` y `frontend/nginx.conf` | ✅ Implementado |
| **9.3 Rate Limiting** | `RateLimitingFilter` (Token Bucket thread-safe por `tenant_id`/IP) + `RateLimitingFilterTest` | ✅ Implementado |

---

## 🐳 Pendiente Únicamente para Entorno Docker / Producción

Las siguientes actividades **no son bloqueantes de código**, sino tareas de verificación, tuning y operación que requieren daemon Docker o infraestructura de producción real:

1. **Suite Testcontainers con PostgreSQL 16 Real (Fase 6.2):**
   - Ejecutar tests de integración contra contenedor `postgres:16-alpine` en CI/Docker para validar queries nativas `JSONB` (`coordenadas_plano`, `caracteristicas`), índices `GIN`, índices compuestos `V11` y migraciones Flyway `V1`–`V12` sin H2.
2. **Ejecución de Load Testing (`k6`) y Tuning DB/HikariCP (Fase 9.2):**
   - Levantar el stack completo (`docker compose up -d postgres redis backend cv-engine`) y ejecutar `k6 run load-tests/k6-stress.js` hasta 100 VUs concurrentes.
   - Analizar métricas en `/actuator/prometheus` (`hikaricp_connections_active`, `http_server_requests_seconds`) y ejecutar `EXPLAIN ANALYZE` sobre queries de `ReporteService` / `TerrenoRepository` si algún endpoint supera `p(95) < 500ms`.
3. **Verificación Operativa de Redis y `cv-engine`:**
   - Confirmar conectividad del backend con `redis:7-alpine` y activar anotaciones `@Cacheable` / TTL por tenant en reportes si la prueba k6 evidencia contención.
   - Validar flujo completo de ingesta de planos PDF/imagen contra el contenedor Python `cv-engine` (OpenCV + Tesseract) y eventos SSE reales.
4. **Hardening de Despliegue Productivo:**
   - Levantar con `SPRING_PROFILES_ACTIVE=prod` y verificar ingestión de logs JSON en agregador (ELK / Grafana Loki).
   - Configurar secretos reales (`JWT_SECRET` ≥ 256 bits, `CORS_ALLOWED_ORIGINS`, `DATABASE_*`, SMTP, credenciales MercadoPago) y terminación TLS en Ingress/Nginx.

---

## 🚀 Backlog Post-MVP (Fuera del Alcance 1.x)

Reservado para evolución comercial del SaaS (ver tabla completa en [`ROADMAP.md`](./ROADMAP.md)):
- **Evolución A (Negocio):** Notificaciones email transaccionales activas en flujos de venta/pago, UI de administración de usuarios/roles por tenant, mapa global multi-proyecto.
- **Evolución B (SaaS Comercial):** Wizard de onboarding de tenants, planes/suscripciones (Free/Pro/Enterprise), facturación recurrente, API pública/webhooks e i18n.
- **Evolución C (IA):** Sugerencia predictiva de precios por m² y fine-tuning OCR para planos catastrales complejos.
