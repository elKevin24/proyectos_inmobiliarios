-- V14: Permisos del módulo Visual Config (Fase 1: Pipeline Builder + Kanban)
INSERT INTO permisos (codigo, nombre, descripcion, modulo) VALUES
('VISUAL_CONFIG_VER', 'Ver configuraciones visuales', 'Permite ver Pipeline/Plano/Dashboard/Form/Workflow configurados', 'VISUAL'),
('VISUAL_CONFIG_CREAR', 'Crear configuraciones visuales', 'Permite crear nuevas versiones de configuraciones visuales', 'VISUAL'),
('VISUAL_CONFIG_EDITAR', 'Editar configuraciones visuales', 'Permite guardar nuevas versiones desde los builders', 'VISUAL'),
('VISUAL_CONFIG_ELIMINAR', 'Eliminar configuraciones visuales', 'Permite eliminar configuraciones visuales', 'VISUAL'),
('VISUAL_CONFIG_EJECUTAR', 'Ejecutar transiciones del pipeline', 'Permite arrastrar cards en el Kanban y ejecutar transiciones', 'VISUAL')
ON CONFLICT (codigo) DO NOTHING;

-- Rol ADMIN recibe los nuevos permisos automáticamente (mismo patrón que V7)
INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id
FROM roles r
JOIN permisos p ON p.codigo LIKE 'VISUAL_CONFIG_%'
WHERE r.nombre = 'ADMIN'
ON CONFLICT DO NOTHING;
