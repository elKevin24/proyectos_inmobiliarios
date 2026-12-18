import { test } from 'node:test';
import assert from 'node:assert/strict';
import {
  cvPixelsToPlano, planoPointToLatLng, latLngToPlanoPoint, circleRadius,
} from './planoCoordinates.js';

const dims = { width: 800, height: 400 }; // aspecto 2:1 → ancho de plano 200

test('cvPixelsToPlano: esquinas de imagen a esquinas del plano', () => {
  const [topLeft, bottomRight, center] = cvPixelsToPlano([
    { x: 0, y: 0 },
    { x: 800, y: 400 },
    { x: 400, y: 200 },
  ], dims);
  assert.deepEqual(topLeft, { x: -100, y: 50 });
  assert.deepEqual(bottomRight, { x: 100, y: -50 });
  assert.deepEqual(center, { x: 0, y: 0 });
});

test('cvPixelsToPlano: punto intermedio conserva proporción', () => {
  const [p] = cvPixelsToPlano([{ x: 200, y: 100 }], dims);
  assert.deepEqual(p, { x: -50, y: 25 });
});

test('cvPixelsToPlano: sin dims o sin puntos devuelve vacío', () => {
  assert.deepEqual(cvPixelsToPlano([{ x: 1, y: 1 }], null), []);
  assert.deepEqual(cvPixelsToPlano([], dims), []);
});

test('planoPointToLatLng y latLngToPlanoPoint son inversos', () => {
  assert.deepEqual(planoPointToLatLng({ x: 3, y: 7 }), [7, 3]);
  assert.deepEqual(latLngToPlanoPoint({ lat: 7, lng: 3 }), { x: 3, y: 7 });
});

test('circleRadius calcula distancia centro-borde', () => {
  assert.equal(circleRadius([{ x: 0, y: 0 }, { x: 3, y: 4 }]), 5);
  assert.equal(circleRadius([{ x: 0, y: 0 }]), 0);
  assert.equal(circleRadius(null), 0);
});
