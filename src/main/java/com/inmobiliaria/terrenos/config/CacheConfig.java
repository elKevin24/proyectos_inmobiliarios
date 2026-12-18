package com.inmobiliaria.terrenos.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;

/**
 * Configuración centralizada de Spring Cache con soporte multi-tenant y degradación resiliente.
 * - En entornos con Redis habilitado (spring.cache.type=redis o por defecto), usa RedisCacheManager con TTL de 5 minutos.
 * - En entornos sin Redis (ej. perfil test con H2 y spring.cache.type=simple), usa ConcurrentMapCacheManager en memoria.
 * - Ante fallos de disponibilidad o timeout en Redis, el CacheErrorHandler registra un warning y permite continuar contra la base de datos.
 */
@Configuration
@EnableCaching(proxyTargetClass = true)
@Slf4j
public class CacheConfig implements CachingConfigurer {

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);

    @Bean
    @ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
    public RedisCacheManager redisCacheManager(RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(DEFAULT_TTL)
                .disableCachingNullValues()
                .serializeKeysWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(RedisSerializer.string())
                )
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(RedisSerializer.json())
                );

        log.info("Configurando RedisCacheManager con TTL de {} minutos", DEFAULT_TTL.toMinutes());
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .build();
    }

    @Bean
    @ConditionalOnMissingBean(CacheManager.class)
    public CacheManager fallbackCacheManager() {
        log.info("Configurando ConcurrentMapCacheManager en memoria como fallback de caché");
        return new ConcurrentMapCacheManager();
    }

    @Bean
    @Override
    public CacheErrorHandler errorHandler() {
        return new ResilientCacheErrorHandler();
    }

    /**
     * Manejador tolerante a fallos de caché (ej. Redis no disponible) para degradar a consultas directas a BD.
     */
    @Slf4j
    static class ResilientCacheErrorHandler implements CacheErrorHandler {

        @Override
        public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
            log.warn("Error al leer de caché '{}' para clave '{}'. Consultando origen de datos: {}",
                    cacheName(cache), key, exception.getMessage());
        }

        @Override
        public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
            log.warn("Error al escribir en caché '{}' para clave '{}'. Continuando sin almacenar en caché: {}",
                    cacheName(cache), key, exception.getMessage());
        }

        @Override
        public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
            log.warn("Error al invalidar caché '{}' para clave '{}': {}",
                    cacheName(cache), key, exception.getMessage());
        }

        @Override
        public void handleCacheClearError(RuntimeException exception, Cache cache) {
            log.warn("Error al limpiar caché '{}': {}",
                    cacheName(cache), exception.getMessage());
        }

        private String cacheName(Cache cache) {
            return cache != null ? cache.getName() : "desconocida";
        }
    }
}
