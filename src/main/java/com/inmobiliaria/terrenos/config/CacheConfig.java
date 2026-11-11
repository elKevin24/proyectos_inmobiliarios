package com.inmobiliaria.terrenos.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;

/**
 * Configuración centralizada de Spring Cache con soporte multi-tenant.
 * - En entornos con Redis habilitado (spring.cache.type=redis), usa RedisCacheManager con TTL de 5 minutos.
 * - En entornos sin Redis (ej. perfil test con H2 y spring.cache.type=simple), usa ConcurrentMapCacheManager en memoria.
 */
@Configuration
@EnableCaching(proxyTargetClass = true)
@Slf4j
public class CacheConfig {

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);

    @Bean
    @ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis")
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
}
