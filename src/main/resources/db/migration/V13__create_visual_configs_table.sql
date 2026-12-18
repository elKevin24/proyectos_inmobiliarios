-- V13: Tabla de configuraciones visuales por tenant
-- Almacena Pipeline, Plano, Dashboard, Form, Workflow configs como JSONB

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
CREATE INDEX idx_visual_configs_tenant_key_active ON visual_configs(tenant_id, config_type, config_key) WHERE is_active = TRUE;
CREATE INDEX idx_visual_configs_jsonb ON visual_configs USING GIN (config_json);

-- Configuración por defecto para Pipeline (se inserta al crear tenant)
-- Se inserta via DataInitializer o primer acceso
COMMENT ON TABLE visual_configs IS 'Configuraciones visuales editables por tenant admin (Pipeline Builder, Plano Editor, Dashboard Builder, Form Builder, Workflow Builder)';
COMMENT ON COLUMN visual_configs.config_type IS 'Tipo de configuración visual: PIPELINE, PLANO, DASHBOARD, FORM, WORKFLOW';
COMMENT ON COLUMN visual_configs.config_key IS 'Clave única por tenant+tipo: ej. "ventas-default", "proyecto-42", "cliente-form"';
COMMENT ON COLUMN visual_configs.config_json IS 'Configuración completa en JSON validada contra Zod schemas';
COMMENT ON COLUMN visual_configs.version IS 'Versionado optimista para concurrencia';