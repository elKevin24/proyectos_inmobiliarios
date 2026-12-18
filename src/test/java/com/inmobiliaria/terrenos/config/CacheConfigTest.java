package com.inmobiliaria.terrenos.config;

import com.inmobiliaria.terrenos.application.dto.reporte.DashboardResponse;
import com.inmobiliaria.terrenos.application.dto.reporte.ProyectoEstadisticasResponse;
import com.inmobiliaria.terrenos.application.port.in.ReporteUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.application.service.ReporteService;
import com.inmobiliaria.terrenos.domain.repository.*;
import com.inmobiliaria.terrenos.infrastructure.context.SpringExecutionContextAdapter;
import com.inmobiliaria.terrenos.infrastructure.tenant.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CacheConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(CacheConfig.class);

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void cuandoCacheTypeEsRedis_creaRedisCacheManagerConTtlDe5Minutos() {
        contextRunner
                .withPropertyValues("spring.cache.type=redis")
                .withBean(RedisConnectionFactory.class, () -> mock(RedisConnectionFactory.class))
                .run(context -> {
                    assertTrue(context.containsBean("redisCacheManager"));
                    CacheManager cacheManager = context.getBean(CacheManager.class);
                    assertInstanceOf(RedisCacheManager.class, cacheManager);

                    Cache cache = cacheManager.getCache("reporte_dashboard");
                    assertNotNull(cache);
                    RedisCache redisCache = assertInstanceOf(RedisCache.class, cache);
                    assertEquals(Duration.ofMinutes(5),
                            redisCache.getCacheConfiguration().getTtlFunction().getTimeToLive("tenant:1", null));
                });
    }

    @Test
    void cuandoCacheTypeEsSimple_usaConcurrentMapCacheManagerFallbackSinRedis() {
        contextRunner
                .withPropertyValues("spring.cache.type=simple")
                .run(context -> {
                    assertFalse(context.containsBean("redisCacheManager"));
                    CacheManager cacheManager = context.getBean(CacheManager.class);
                    assertInstanceOf(ConcurrentMapCacheManager.class, cacheManager);
                    assertNotNull(context.getBean(CacheErrorHandler.class));
                });
    }

    @Test
    void cacheErrorHandler_capturaExcepcionesEnGetPutEvictClearSinPropagarlas() {
        CacheErrorHandler errorHandler = new CacheConfig.ResilientCacheErrorHandler();
        Cache cache = mock(Cache.class);
        when(cache.getName()).thenReturn("reporte_dashboard");
        RuntimeException redisError = new RedisConnectionFailureException("Connection refused: localhost:6379");

        assertDoesNotThrow(() -> errorHandler.handleCacheGetError(redisError, cache, "tenant:1"));
        assertDoesNotThrow(() -> errorHandler.handleCachePutError(redisError, cache, "tenant:1", "valor"));
        assertDoesNotThrow(() -> errorHandler.handleCacheEvictError(redisError, cache, "tenant:1"));
        assertDoesNotThrow(() -> errorHandler.handleCacheClearError(redisError, cache));
        assertDoesNotThrow(() -> errorHandler.handleCacheGetError(new RuntimeException("Error sin cache"), null, "k"));
    }

    @Test
    void reporteService_cuandoRedisFallaEnGetYPut_consultaBdSinLanzarExcepcion() {
        Cache failingCache = mock(Cache.class);
        when(failingCache.getName()).thenReturn("reporte_dashboard");
        when(failingCache.get(any())).thenThrow(new RedisConnectionFailureException("Redis no disponible"));
        doThrow(new RedisConnectionFailureException("Redis no disponible")).when(failingCache).put(any(), any());

        CacheManager failingCacheManager = mock(CacheManager.class);
        when(failingCacheManager.getCache("reporte_dashboard")).thenReturn(failingCache);

        new ApplicationContextRunner()
                .withPropertyValues("spring.cache.type=simple")
                .withBean(CacheManager.class, () -> failingCacheManager)
                .withUserConfiguration(CacheConfig.class, ReporteCacheTestConfig.class)
                .run(context -> {
                    ReporteUseCase reporteService = context.getBean(ReporteUseCase.class);
                    ProyectoRepository proyectoRepo = context.getBean(ProyectoRepository.class);
                    TerrenoRepository terrenoRepo = context.getBean(TerrenoRepository.class);
                    CotizacionRepository cotizacionRepo = context.getBean(CotizacionRepository.class);
                    ApartadoRepository apartadoRepo = context.getBean(ApartadoRepository.class);
                    VentaRepository ventaRepo = context.getBean(VentaRepository.class);

                    when(proyectoRepo.findByTenantIdAndDeletedFalse(any())).thenReturn(Collections.emptyList());
                    when(terrenoRepo.findByTenantIdAndDeletedFalse(any())).thenReturn(Collections.emptyList());
                    when(cotizacionRepo.countByTenantIdAndDeletedFalse(1L)).thenReturn(7L);
                    when(cotizacionRepo.findCotizacionesVigentes(any(), any())).thenReturn(Collections.emptyList());
                    when(apartadoRepo.countByTenantIdAndEstadoAndDeletedFalse(any(), any())).thenReturn(0L);
                    when(apartadoRepo.findApartadosVigentes(any(), any())).thenReturn(Collections.emptyList());
                    when(apartadoRepo.findApartadosVencidos(any(), any())).thenReturn(Collections.emptyList());
                    when(ventaRepo.countByTenantIdAndDeletedFalse(any())).thenReturn(0L);
                    when(ventaRepo.countByTenantIdAndEstadoAndDeletedFalse(any(), any())).thenReturn(0L);
                    when(ventaRepo.sumTotalVentas(any())).thenReturn(BigDecimal.ZERO);
                    when(ventaRepo.sumTotalComisiones(any())).thenReturn(BigDecimal.ZERO);

                    TenantContext.setTenantId(1L);
                    DashboardResponse dashboard = assertDoesNotThrow(reporteService::obtenerDashboard);
                    assertNotNull(dashboard);
                    assertEquals(7L, dashboard.getTotalCotizaciones());
                    verify(failingCache).get("tenant:1");
                    verify(failingCache).put(eq("tenant:1"), any(DashboardResponse.class));
                    verify(cotizacionRepo, times(1)).countByTenantIdAndDeletedFalse(1L);
                });
    }

    @Test
    void redisJsonSerializer_serializaYDeserializaReportesSinError() {
        RedisSerializer<Object> serializer = RedisSerializer.json();

        DashboardResponse dashboard = DashboardResponse.builder()
                .totalProyectos(2L)
                .proyectosActivos(1L)
                .proyectosFinalizados(1L)
                .totalTerrenos(10L)
                .terrenosDisponibles(5L)
                .terrenosApartados(3L)
                .terrenosVendidos(2L)
                .porcentajeOcupacion(new BigDecimal("50.00"))
                .totalCotizaciones(4L)
                .cotizacionesVigentes(2L)
                .totalApartados(3L)
                .apartadosVigentes(2L)
                .apartadosVencidos(1L)
                .totalVentas(2L)
                .ventasPendientes(1L)
                .ventasPagadas(1L)
                .montoTotalVentas(new BigDecimal("500000.00"))
                .montoTotalComisiones(new BigDecimal("25000.00"))
                .ticketPromedio(new BigDecimal("250000.00"))
                .tasaConversion(new BigDecimal("50.00"))
                .build();

        byte[] serializedDashboard = serializer.serialize(dashboard);
        assertNotNull(serializedDashboard);
        Object deserializedDashboard = serializer.deserialize(serializedDashboard);
        assertEquals(dashboard, deserializedDashboard);

        List<ProyectoEstadisticasResponse> proyectos = new ArrayList<>(List.of(
                ProyectoEstadisticasResponse.builder()
                        .proyectoId(10L)
                        .proyectoNombre("Residencial Sol")
                        .totalTerrenos(20)
                        .terrenosDisponibles(10)
                        .terrenosApartados(5)
                        .terrenosVendidos(5)
                        .porcentajeOcupacion(new BigDecimal("50.00"))
                        .porcentajeDisponibilidad(new BigDecimal("50.00"))
                        .montoTotalVentas(new BigDecimal("1000000.00"))
                        .numeroVentas(5L)
                        .ticketPromedio(new BigDecimal("200000.00"))
                        .build()
        ));

        byte[] serializedProyectos = serializer.serialize(proyectos);
        assertNotNull(serializedProyectos);
        Object deserializedProyectos = serializer.deserialize(serializedProyectos);
        assertEquals(proyectos, deserializedProyectos);
    }

    @Test
    void reporteServiceCache_aislaResultadosPorTenantId() {
        new ApplicationContextRunner()
                .withPropertyValues("spring.cache.type=simple")
                .withUserConfiguration(CacheConfig.class, ReporteCacheTestConfig.class)
                .run(context -> {
                    ReporteUseCase reporteService = context.getBean(ReporteUseCase.class);
                    ProyectoRepository proyectoRepo = context.getBean(ProyectoRepository.class);
                    TerrenoRepository terrenoRepo = context.getBean(TerrenoRepository.class);
                    CotizacionRepository cotizacionRepo = context.getBean(CotizacionRepository.class);
                    ApartadoRepository apartadoRepo = context.getBean(ApartadoRepository.class);
                    VentaRepository ventaRepo = context.getBean(VentaRepository.class);

                    when(proyectoRepo.findByTenantIdAndDeletedFalse(any())).thenReturn(Collections.emptyList());
                    when(terrenoRepo.findByTenantIdAndDeletedFalse(any())).thenReturn(Collections.emptyList());
                    when(cotizacionRepo.countByTenantIdAndDeletedFalse(1L)).thenReturn(11L);
                    when(cotizacionRepo.countByTenantIdAndDeletedFalse(2L)).thenReturn(22L);
                    when(cotizacionRepo.findCotizacionesVigentes(any(), any())).thenReturn(Collections.emptyList());
                    when(apartadoRepo.countByTenantIdAndEstadoAndDeletedFalse(any(), any())).thenReturn(0L);
                    when(apartadoRepo.findApartadosVigentes(any(), any())).thenReturn(Collections.emptyList());
                    when(apartadoRepo.findApartadosVencidos(any(), any())).thenReturn(Collections.emptyList());
                    when(ventaRepo.countByTenantIdAndDeletedFalse(any())).thenReturn(0L);
                    when(ventaRepo.countByTenantIdAndEstadoAndDeletedFalse(any(), any())).thenReturn(0L);
                    when(ventaRepo.sumTotalVentas(any())).thenReturn(BigDecimal.ZERO);
                    when(ventaRepo.sumTotalComisiones(any())).thenReturn(BigDecimal.ZERO);

                    // Tenant 1: primera llamada consulta BD, segunda reutiliza caché
                    TenantContext.setTenantId(1L);
                    DashboardResponse tenant1First = reporteService.obtenerDashboard();
                    DashboardResponse tenant1Second = reporteService.obtenerDashboard();
                    assertEquals(11L, tenant1First.getTotalCotizaciones());
                    assertEquals(11L, tenant1Second.getTotalCotizaciones());
                    verify(cotizacionRepo, times(1)).countByTenantIdAndDeletedFalse(1L);

                    // Tenant 2: clave distinta en caché, no recibe datos del Tenant 1
                    TenantContext.setTenantId(2L);
                    DashboardResponse tenant2First = reporteService.obtenerDashboard();
                    assertEquals(22L, tenant2First.getTotalCotizaciones());
                    verify(cotizacionRepo, times(1)).countByTenantIdAndDeletedFalse(2L);
                });
    }

    @Configuration
    static class ReporteCacheTestConfig {
        @Bean ProyectoRepository proyectoRepository() { return mock(ProyectoRepository.class); }
        @Bean TerrenoRepository terrenoRepository() { return mock(TerrenoRepository.class); }
        @Bean CotizacionRepository cotizacionRepository() { return mock(CotizacionRepository.class); }
        @Bean ApartadoRepository apartadoRepository() { return mock(ApartadoRepository.class); }
        @Bean VentaRepository ventaRepository() { return mock(VentaRepository.class); }
        @Bean ExecutionContextPort executionContextPort() { return new SpringExecutionContextAdapter(); }

        @Bean
        ReporteService reporteService(
                ProyectoRepository proyectoRepository,
                TerrenoRepository terrenoRepository,
                CotizacionRepository cotizacionRepository,
                ApartadoRepository apartadoRepository,
                VentaRepository ventaRepository,
                ExecutionContextPort executionContextPort
        ) {
            return new ReporteService(
                    proyectoRepository,
                    terrenoRepository,
                    cotizacionRepository,
                    apartadoRepository,
                    ventaRepository,
                    executionContextPort
            );
        }
    }
}
