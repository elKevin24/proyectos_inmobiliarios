import http from 'k6/http';
import { check, group, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const BASE_URL = (__ENV.BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');
const TEST_EMAIL = __ENV.TEST_EMAIL || 'admin@terrenos.com';
const TEST_PASSWORD = __ENV.TEST_PASSWORD || 'admin123';
const THINK_TIME_SEC = Number(__ENV.THINK_TIME_SEC || 1);

// Métricas granulares por endpoint para análisis SRE de cuellos de botella
const loginDuration = new Trend('login_duration', true);
const proyectosDuration = new Trend('proyectos_duration', true);
const terrenosDuration = new Trend('terrenos_duration', true);
const dashboardDuration = new Trend('dashboard_duration', true);
const flowErrors = new Rate('flow_errors');

export const options = {
  stages: [
    { duration: '30s', target: 25 },  // Warm-up inicial
    { duration: '1m', target: 50 },   // Carga intermedia
    { duration: '1m', target: 100 },  // Rampa hasta pico de 100 VUs concurrentes
    { duration: '2m', target: 100 },  // Meseta sostenida de estrés (100 VUs)
    { duration: '30s', target: 0 },   // Cool-down ordenado
  ],
  thresholds: {
    http_req_duration: ['p(95)<500'],
    http_req_failed: ['rate<0.01'],
    flow_errors: ['rate<0.01'],
  },
};

function buildAuthHeaders(token) {
  return {
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/json',
    },
  };
}

export default function () {
  let accessToken = null;
  let hasError = false;

  group('01_auth_login', () => {
    const payload = JSON.stringify({
      email: TEST_EMAIL,
      password: TEST_PASSWORD,
    });

    const res = http.post(`${BASE_URL}/api/v1/auth/login`, payload, {
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
      },
      tags: { endpoint: 'auth_login' },
    });

    loginDuration.add(res.timings.duration);

    const ok = check(res, {
      'login status is 200': (r) => r.status === 200,
      'login returns access_token': (r) => {
        try {
          const body = r.json();
          return Boolean(body && body.access_token);
        } catch (_) {
          return false;
        }
      },
    });

    if (ok) {
      accessToken = res.json('access_token');
    } else {
      hasError = true;
    }
  });

  if (!accessToken) {
    flowErrors.add(true);
    sleep(THINK_TIME_SEC);
    return;
  }

  const authParams = buildAuthHeaders(accessToken);

  group('02_listar_proyectos', () => {
    const res = http.get(`${BASE_URL}/api/v1/proyectos?page=0&size=20`, {
      ...authParams,
      tags: { endpoint: 'proyectos_list' },
    });

    proyectosDuration.add(res.timings.duration);

    const ok = check(res, {
      'proyectos status is 200': (r) => r.status === 200,
      'proyectos returns paged content': (r) => {
        try {
          const body = r.json();
          return Boolean(body && Array.isArray(body.content));
        } catch (_) {
          return false;
        }
      },
    });

    if (!ok) {
      hasError = true;
    }
  });

  group('03_listar_terrenos', () => {
    const res = http.get(`${BASE_URL}/api/v1/terrenos`, {
      ...authParams,
      tags: { endpoint: 'terrenos_list' },
    });

    terrenosDuration.add(res.timings.duration);

    const ok = check(res, {
      'terrenos status is 200': (r) => r.status === 200,
      'terrenos returns JSON array': (r) => {
        try {
          return Array.isArray(r.json());
        } catch (_) {
          return false;
        }
      },
    });

    if (!ok) {
      hasError = true;
    }
  });

  group('04_reportes_dashboard', () => {
    const res = http.get(`${BASE_URL}/api/v1/reportes/dashboard`, {
      ...authParams,
      tags: { endpoint: 'reportes_dashboard' },
    });

    dashboardDuration.add(res.timings.duration);

    const ok = check(res, {
      'dashboard status is 200': (r) => r.status === 200,
      'dashboard returns metrics object': (r) => {
        try {
          const body = r.json();
          return body !== null && typeof body === 'object' && !Array.isArray(body);
        } catch (_) {
          return false;
        }
      },
    });

    if (!ok) {
      hasError = true;
    }
  });

  flowErrors.add(hasError);
  sleep(THINK_TIME_SEC);
}
