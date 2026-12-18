-- V15: Columnas de soft-delete que exige BaseEntity en visual_configs.
-- V13 omitió `deleted`/`deleted_at`; VisualConfig extiende
-- TenantBaseEntity -> BaseEntity y usa @SQLRestriction("deleted = false"),
-- por lo que sin estas columnas cualquier consulta JPA falla en PostgreSQL.
-- IF NOT EXISTS: seguro en BDs nuevas (V13) y en las que ya aplicaron V13.
ALTER TABLE visual_configs ADD COLUMN IF NOT EXISTS deleted BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE visual_configs ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_visual_configs_deleted
    ON visual_configs(tenant_id, deleted);
