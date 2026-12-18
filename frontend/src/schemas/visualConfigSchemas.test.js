import { test } from 'node:test';
import assert from 'node:assert/strict';
import { validatePipelineConfig, validatePlanoConfig } from './visualConfigSchemas.js';

const validConfig = {
  version: 1,
  stages: [
    { id: 'DISPONIBLE', name: 'Disponible', order: 0, color: '#22C55E', isInitial: true },
    { id: 'APARTADO', name: 'Apartado', order: 1, color: '#F59E0B' },
    { id: 'VENDIDO', name: 'Vendido', order: 2, color: '#6B7280', isFinal: true },
  ],
  transitions: [
    {
      id: 'disponible-a-apartado',
      fromStage: 'DISPONIBLE',
      toStage: 'APARTADO',
      label: 'Apartar',
      actions: [{ id: 'crear-apartado', type: 'CREATE_RECORD', params: { recordType: 'APARTADO' } }],
    },
  ],
};

test('acepta un pipeline válido de 3 etapas', () => {
  const result = validatePipelineConfig(validConfig);
  assert.equal(result.success, true, result.errors.join('; '));
});

test('rechaza menos de 2 etapas', () => {
  const result = validatePipelineConfig({ stages: [validConfig.stages[0]] });
  assert.equal(result.success, false);
  assert.ok(result.errors.length > 0);
});

test('rechaza etapas duplicadas y transiciones a etapas inexistentes', () => {
  const dup = validatePipelineConfig({
    ...validConfig,
    stages: [validConfig.stages[0], { ...validConfig.stages[0], order: 1 }],
    transitions: [{ id: 'x', fromStage: 'DISPONIBLE', toStage: 'NOPE' }],
  });
  assert.equal(dup.success, false);
  assert.ok(dup.errors.some((e) => e.includes('duplicadas')));
  assert.ok(dup.errors.some((e) => e.includes('inexistente')));
});

const validPlano = {
  version: 1,
  layers: [
    { id: 'imagen', name: 'Imagen de fondo', type: 'image', order: 0 },
    { id: 'lotes', name: 'Lotes', type: 'polygon', order: 10, dataSource: 'terrenos' },
    { id: 'vias', name: 'Vías', type: 'polyline', order: 40, dataSource: 'vias' },
  ],
  stateStyles: {
    DISPONIBLE: { fillColor: '#4CAF50', fillOpacity: 0.3, showLabel: true },
    VENDIDO: { fillColor: '#F44336' },
  },
  snap: { vertices: true, edges: true, tolerance: 10 },
  tools: { polygon: true, rectangle: true, marker: true, measure: true },
};

test('plano válido pasa validación', () => {
  const result = validatePlanoConfig(validPlano);
  assert.equal(result.success, true, result.errors.join('; '));
});

test('plano sin capas o con capas duplicadas es rechazado', () => {
  assert.equal(validatePlanoConfig({ layers: [] }).success, false);
  const dup = validatePlanoConfig({
    layers: [validPlano.layers[1], { ...validPlano.layers[1], order: 20 }],
  });
  assert.equal(dup.success, false);
  assert.ok(dup.errors.some((e) => e.includes('duplicadas')));
});

test('plano con color inválido en estilos es rechazado', () => {
  const result = validatePlanoConfig({
    ...validPlano,
    stateStyles: { DISPONIBLE: { fillColor: 'verde' } },
  });
  assert.equal(result.success, false);
});

test('rechaza tipos de acción no soportados en Fase 1', () => {
  const result = validatePipelineConfig({
    ...validConfig,
    transitions: [{ id: 't', fromStage: 'DISPONIBLE', toStage: 'APARTADO', actions: [{ id: 'a', type: 'TELEPORT' }] }],
  });
  assert.equal(result.success, false);
});
