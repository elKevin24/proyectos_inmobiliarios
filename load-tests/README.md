# Load Testing Suite (k6) — Terrenos SaaS Backend

Suite de pruebas de carga y estrés en **k6** diseñada para validar el comportamiento del backend multi-tenant bajo **100 usuarios virtuales (VUs) concurrentes**.

## Escenario (`k6-stress.js`)

### Perfil de Carga (`stages`)
1. `30s` -> `25 VUs` (warm-up inicial)
2. `1m` -> `50 VUs` (carga intermedia)
3. `1m` -> `100 VUs` (rampa hasta pico objetivo)
4. `2m` -> `100 VUs` (meseta sostenida de estrés)
5. `30s` -> `0 VUs` (cool-down)

**Duración total:** `5 minutos`.

### Flujo por Iteración
Cada VU ejecuta de forma secuencial el flujo crítico de lectura/autenticación:
1. `POST /api/v1/auth/login` -> obtiene `access_token` JWT.
2. `GET /api/v1/proyectos?page=0&size=20` -> valida respuesta paginada (`content`).
3. `GET /api/v1/terrenos` -> valida listado de lotes.
4. `GET /api/v1/reportes/dashboard` -> valida KPIs del dashboard.

### Thresholds (SLOs)
- `http_req_duration`: `p(95) < 500ms`
- `http_req_failed`: `rate < 1%` (`rate<0.01`)
- `flow_errors`: `rate < 1%` (`rate<0.01`)

---

## Requisitos Previos

1. Levantar la infraestructura (PostgreSQL, Redis, Backend):
   ```bash
   docker compose up -d postgres redis backend
   ```
   > **Nota sobre Rate Limiting y BCrypt:**
   > - [`RateLimitingFilter`](../src/main/java/com/inmobiliaria/terrenos/infrastructure/security/RateLimitingFilter.java) limita por defecto a `300 req/min` por tenant/IP en entornos no-test. Para pruebas de estrés de 100 VUs sobre el mismo tenant, ajusta temporalmente `APP_RATE_LIMIT_REQUESTS_PER_MINUTE=10000` o `APP_RATE_LIMIT_ENABLED=false` en el entorno de carga.
   > - Si deseas validar al mismo tiempo los logs JSON estructurados de producción, levanta el backend con `SPRING_PROFILES_ACTIVE=prod`.

2. Instalar [k6](https://k6.io/docs/get-started/installation/) o usar Docker (`grafana/k6`).

---

## Ejecución

### Opción A: k6 instalado localmente
```bash
k6 run load-tests/k6-stress.js
```

Con parámetros personalizados:
```bash
k6 run \
  -e BASE_URL=http://localhost:8080 \
  -e TEST_EMAIL=admin@terrenos.com \
  -e TEST_PASSWORD=admin123 \
  -e THINK_TIME_SEC=1 \
  load-tests/k6-stress.js
```

### Opción B: k6 vía Docker (sin instalación local)
```bash
docker run --rm -i --network=host \
  -e BASE_URL=http://localhost:8080 \
  -e TEST_EMAIL=admin@terrenos.com \
  -e TEST_PASSWORD=admin123 \
  grafana/k6 run - < load-tests/k6-stress.js
```
*(En Windows/macOS con Docker Desktop, usar `BASE_URL=http://host.docker.internal:8080` sin `--network=host`.)*

### Exportar métricas para análisis / Prometheus
```bash
k6 run --summary-export=load-tests/summary.json load-tests/k6-stress.js
```

---

## Variables de Entorno Soportadas

| Variable | Valor por defecto | Descripción |
|----------|-------------------|-------------|
| `BASE_URL` | `http://localhost:8080` | URL base del backend (sin slash final) |
| `TEST_EMAIL` | `admin@terrenos.com` | Usuario semilla creado por `DataInitializer` |
| `TEST_PASSWORD` | `admin123` | Contraseña del usuario de pruebas |
| `THINK_TIME_SEC` | `1` | Pausa entre iteraciones por VU (segundos) |

---

## Qué Observar Durante la Prueba

- **Latencia de `auth_login`:** `SecurityConfig` usa `BCryptPasswordEncoder(12)` (~200-400 ms CPU-bound por hash), lo cual domina `p(95)` si no hay suficiente CPU asignada al contenedor.
- **Pool HikariCP y PostgreSQL:** Monitorear `hikaricp_connections_active` y `http_server_requests_seconds` en `/actuator/prometheus` para detectar saturación de conexiones (`maximum-pool-size: 10`).
- **Logs estructurados (`prod`):** Verificar en `docker compose logs -f backend` que cada línea sea JSON válido con `tenantId` y sin stacktraces multilínea sin escapar.
