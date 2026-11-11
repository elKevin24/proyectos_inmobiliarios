package com.inmobiliaria.terrenos.interfaces.rest;

import com.inmobiliaria.terrenos.domain.entity.Proyecto;
import com.inmobiliaria.terrenos.domain.entity.Tenant;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.enums.EstadoProyecto;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.domain.enums.TipoPrecio;
import com.inmobiliaria.terrenos.domain.repository.ProyectoRepository;
import com.inmobiliaria.terrenos.domain.repository.TenantRepository;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.infrastructure.PostgresTestContainerBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pruebas de integración reales contra PostgreSQL 16 (Testcontainers).
 * Valida migraciones Flyway V1..V12, columnas JSONB, índices GIN y aislamiento multi-tenant
 * usando operadores nativos de PostgreSQL (@> y ->>).
 */
@Tag("postgres")
class PostgresJsonbGinIntegrationTest extends PostgresTestContainerBase {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private ProyectoRepository proyectoRepository;

    @Autowired
    private TerrenoRepository terrenoRepository;

    @Test
    @DisplayName("Flyway aplica todas las migraciones V1..V12 en PostgreSQL 16 real")
    void flywayDebeAplicarTodasLasMigracionesV1aV12EnPostgres16() {
        String pgVersion = jdbcTemplate.queryForObject("SELECT version()", String.class);
        assertThat(pgVersion).contains("PostgreSQL 16");

        List<String> versionesAplicadas = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );

        assertThat(versionesAplicadas)
                .containsExactly("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12");

        Integer fallidas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = false",
                Integer.class
        );
        assertThat(fallidas).isZero();
    }

    @Test
    @DisplayName("Columnas JSONB e índices GIN existen en el catálogo de PostgreSQL")
    void columnasJsonbEIndicesGinDebenExistirEnPgIndexes() {
        List<String> columnasJsonbTerrenos = jdbcTemplate.queryForList(
                """
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'terrenos'
                  AND data_type = 'jsonb'
                """,
                String.class
        );

        assertThat(columnasJsonbTerrenos)
                .contains("coordenadas_plano", "poligono", "caracteristicas");

        List<Map<String, Object>> indicesGin = jdbcTemplate.queryForList(
                """
                SELECT indexname, tablename, indexdef
                FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexdef ILIKE '%USING gin%'
                """
        );

        List<String> nombresIndicesGin = indicesGin.stream()
                .map(row -> (String) row.get("indexname"))
                .toList();

        assertThat(nombresIndicesGin).contains(
                "idx_terrenos_caracteristicas",
                "idx_clientes_preferencias",
                "idx_audit_simple_metadata",
                "idx_audit_archive_datos"
        );
    }

    @Test
    @DisplayName("Operadores nativos JSONB (@> y ->>) sobre terrenos operan respetando tenant_id")
    void consultasNativasJsonbOperanRespetandoTenantId() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Tenant tenantA = tenantRepository.save(Tenant.builder()
                .nombre("Inmobiliaria Alfa " + suffix)
                .email("alfa_" + suffix + "@test.com")
                .activo(true)
                .build());

        Tenant tenantB = tenantRepository.save(Tenant.builder()
                .nombre("Inmobiliaria Beta " + suffix)
                .email("beta_" + suffix + "@test.com")
                .activo(true)
                .build());

        try {
            Proyecto proyectoA = proyectoRepository.save(Proyecto.builder()
                    .tenantId(tenantA.getId())
                    .nombre("Residencial Alfa " + suffix)
                    .direccion("Av. Central 100")
                    .tipoPrecio(TipoPrecio.FIJO)
                    .estadoProyecto(EstadoProyecto.EN_VENTA)
                    .build());

            Proyecto proyectoB = proyectoRepository.save(Proyecto.builder()
                    .tenantId(tenantB.getId())
                    .nombre("Residencial Beta " + suffix)
                    .direccion("Av. Norte 200")
                    .tipoPrecio(TipoPrecio.FIJO)
                    .estadoProyecto(EstadoProyecto.EN_VENTA)
                    .build());

            terrenoRepository.save(Terreno.builder()
                    .tenantId(tenantA.getId())
                    .proyectoId(proyectoA.getId())
                    .numeroLote("A-01")
                    .area(new BigDecimal("180.00"))
                    .precioBase(new BigDecimal("900000.00"))
                    .precioFinal(new BigDecimal("900000.00"))
                    .estado(EstadoTerreno.DISPONIBLE)
                    .coordenadasPlano("{\"x\": 120, \"y\": 340, \"zona\": \"Norte\"}")
                    .poligono("{\"type\": \"Polygon\", \"coordinates\": [[[0,0],[10,0],[10,18],[0,18],[0,0]]]}")
                    .caracteristicas("{\"esquina\": true, \"orientacion\": \"NORTE\", \"servicios\": [\"agua\", \"luz\"]}")
                    .build());

            terrenoRepository.save(Terreno.builder()
                    .tenantId(tenantA.getId())
                    .proyectoId(proyectoA.getId())
                    .numeroLote("A-02")
                    .area(new BigDecimal("150.00"))
                    .precioBase(new BigDecimal("750000.00"))
                    .precioFinal(new BigDecimal("750000.00"))
                    .estado(EstadoTerreno.DISPONIBLE)
                    .coordenadasPlano("{\"x\": 260, \"y\": 180, \"zona\": \"Sur\"}")
                    .caracteristicas("{\"esquina\": false, \"orientacion\": \"SUR\", \"servicios\": [\"agua\"]}")
                    .build());

            terrenoRepository.save(Terreno.builder()
                    .tenantId(tenantB.getId())
                    .proyectoId(proyectoB.getId())
                    .numeroLote("B-01")
                    .area(new BigDecimal("200.00"))
                    .precioBase(new BigDecimal("1100000.00"))
                    .precioFinal(new BigDecimal("1100000.00"))
                    .estado(EstadoTerreno.DISPONIBLE)
                    .coordenadasPlano("{\"x\": 120, \"y\": 340, \"zona\": \"Norte\"}")
                    .caracteristicas("{\"esquina\": true, \"orientacion\": \"NORTE\", \"servicios\": [\"agua\", \"luz\"]}")
                    .build());

            // Consulta nativa con operador @> (GIN-indexed) aislada por tenant_id
            List<String> lotesEsquinaConLuzTenantA = jdbcTemplate.queryForList(
                    """
                    SELECT numero_lote
                    FROM terrenos
                    WHERE tenant_id = ?
                      AND deleted = false
                      AND caracteristicas @> CAST(? AS jsonb)
                    ORDER BY numero_lote
                    """,
                    String.class,
                    tenantA.getId(),
                    "{\"esquina\": true, \"servicios\": [\"luz\"]}"
            );
            assertThat(lotesEsquinaConLuzTenantA).containsExactly("A-01");

            List<String> lotesEsquinaConLuzTenantB = jdbcTemplate.queryForList(
                    """
                    SELECT numero_lote
                    FROM terrenos
                    WHERE tenant_id = ?
                      AND deleted = false
                      AND caracteristicas @> CAST(? AS jsonb)
                    ORDER BY numero_lote
                    """,
                    String.class,
                    tenantB.getId(),
                    "{\"esquina\": true, \"servicios\": [\"luz\"]}"
            );
            assertThat(lotesEsquinaConLuzTenantB).containsExactly("B-01");

            // Consulta nativa con operador ->> sobre coordenadas_plano aislada por tenant_id
            List<String> lotesZonaNorteTenantA = jdbcTemplate.queryForList(
                    """
                    SELECT numero_lote
                    FROM terrenos
                    WHERE tenant_id = ?
                      AND deleted = false
                      AND coordenadas_plano ->> 'zona' = ?
                      AND (coordenadas_plano ->> 'x')::int >= ?
                    ORDER BY numero_lote
                    """,
                    String.class,
                    tenantA.getId(),
                    "Norte",
                    100
            );
            assertThat(lotesZonaNorteTenantA).containsExactly("A-01");

            // Consulta nativa con operador @> sobre coordenadas_plano aislada por tenant_id
            List<String> lotesZonaSurTenantA = jdbcTemplate.queryForList(
                    """
                    SELECT numero_lote
                    FROM terrenos
                    WHERE tenant_id = ?
                      AND deleted = false
                      AND coordenadas_plano @> CAST(? AS jsonb)
                    ORDER BY numero_lote
                    """,
                    String.class,
                    tenantA.getId(),
                    "{\"zona\": \"Sur\"}"
            );
            assertThat(lotesZonaSurTenantA).containsExactly("A-02");
        } finally {
            jdbcTemplate.update("DELETE FROM tenants WHERE id IN (?, ?)", tenantA.getId(), tenantB.getId());
        }
    }
}
