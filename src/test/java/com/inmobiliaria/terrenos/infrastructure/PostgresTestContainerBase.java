package com.inmobiliaria.terrenos.infrastructure;

import com.inmobiliaria.terrenos.TerrenosSaasApplication;
import com.inmobiliaria.terrenos.domain.entity.Permiso;
import com.inmobiliaria.terrenos.domain.repository.PermisoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

/**
 * Clase base para pruebas de integración reales contra PostgreSQL 16 usando Testcontainers.
 * Ejecuta todas las migraciones Flyway y valida el esquema JPA contra PostgreSQL real.
 * Se omite automáticamente cuando Docker no está disponible en el entorno local.
 */
@SpringBootTest(classes = TerrenosSaasApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
public abstract class PostgresTestContainerBase {

    @Container
    static final PostgreSQLContainer POSTGRES_CONTAINER = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("terrenos_test")
            .withUsername("postgres")
            .withPassword("postgres");

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES_CONTAINER::getJdbcUrl);
        registry.add("spring.datasource.driver-class-name", POSTGRES_CONTAINER::getDriverClassName);
        registry.add("spring.datasource.username", POSTGRES_CONTAINER::getUsername);
        registry.add("spring.datasource.password", POSTGRES_CONTAINER::getPassword);

        // Sobrescribir el dialecto H2 y ddl-auto de application-test.yml para validar contra PostgreSQL real
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.jpa.defer-datasource-initialization", () -> "false");

        // Habilitar Flyway para aplicar V1..V12 en PostgreSQL 16
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.flyway.locations", () -> "classpath:db/migration");
        registry.add("spring.flyway.validate-on-migrate", () -> "true");
    }

    @Autowired
    private PermisoRepository permisoRepository;

    @BeforeEach
    protected void setupPermisos() {
        // V7__insert_initial_data.sql ya siembra los permisos; esto actúa como respaldo idempotente
        if (permisoRepository.count() == 0) {
            List.of(
                    "PROYECTO_CREAR", "PROYECTO_VER", "PROYECTO_EDITAR", "PROYECTO_ELIMINAR",
                    "FASE_VER", "FASE_CREAR", "FASE_EDITAR", "FASE_ELIMINAR",
                    "TERRENO_CREAR", "TERRENO_VER", "TERRENO_EDITAR", "TERRENO_ELIMINAR",
                    "COTIZACION_CREAR", "COTIZACION_VER", "COTIZACION_ELIMINAR",
                    "APARTADO_CREAR", "APARTADO_EDITAR", "APARTADO_CANCELAR", "APARTADO_ELIMINAR", "APARTADO_VER",
                    "VENTA_CREAR", "VENTA_EDITAR", "VENTA_CANCELAR", "VENTA_ELIMINAR", "VENTA_VER",
                    "USUARIO_CREAR", "USUARIO_EDITAR", "USUARIO_ELIMINAR", "USUARIO_VER", "USUARIO_ASIGNAR_ROLES",
                    "REPORTE_VER", "REPORTE_VENTAS", "REPORTE_DISPONIBILIDAD", "REPORTE_RENTABILIDAD",
                    "REPORTE_COMISIONES", "REPORTE_APARTADOS", "REPORTE_INGRESOS", "REPORTE_ACTIVIDAD", "REPORTE_PRECIOS",
                    "AUDITORIA_VER", "AUDITORIA_EXPORTAR",
                    "CONFIG_EMPRESA", "CONFIG_PRECIOS", "CONFIG_SISTEMA",
                    "CLIENTE_VER", "CLIENTE_CREAR", "CLIENTE_EDITAR", "CLIENTE_ELIMINAR",
                    "PLAN_PAGO_VER", "PLAN_PAGO_CREAR", "PLAN_PAGO_EDITAR", "PLAN_PAGO_ELIMINAR",
                    "PAGO_REGISTRAR", "PAGO_CREAR", "PAGO_VER", "PAGO_ELIMINAR",
                    "ARCHIVO_CREAR", "ARCHIVO_SUBIR", "ARCHIVO_VER", "ARCHIVO_ELIMINAR",
                    "ADMIN"
            ).forEach(codigo -> permisoRepository.save(
                    Permiso.builder()
                            .codigo(codigo)
                            .nombre(codigo)
                            .modulo(codigo.split("_")[0])
                            .build()));
        }
    }
}
