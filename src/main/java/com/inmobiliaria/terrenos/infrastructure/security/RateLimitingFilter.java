package com.inmobiliaria.terrenos.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.infrastructure.tenant.TenantContext;
import com.inmobiliaria.terrenos.shared.exception.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/**
 * Filtro de limitación de tasa (Rate Limiting) basado en Token Bucket thread-safe.
 * Aplica límites por tenant_id (cuando está autenticado en TenantContext) o por IP del cliente.
 */
@Component
@Slf4j
public class RateLimitingFilter extends OncePerRequestFilter {

    public static final String HEADER_RATE_LIMIT_REMAINING = "X-RateLimit-Remaining";
    public static final String HEADER_RATE_LIMIT_LIMIT = "X-RateLimit-Limit";
    public static final String HEADER_RETRY_AFTER = "Retry-After";

    private static final int MAX_BUCKETS = 10_000;
    private static final long CLEANUP_INTERVAL_REQUESTS = 500L;
    private static final long STALE_BUCKET_NANOS = TimeUnit.MINUTES.toNanos(5);
    private static final double NANOS_PER_MINUTE = 60_000_000_000.0;

    private final ObjectMapper objectMapper;
    private final Environment environment;
    private final boolean enabled;
    private final int requestsPerMinute;
    private final LongSupplier nanoTimeSupplier;

    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final AtomicLong requestCounter = new AtomicLong(0);

    @Autowired
    public RateLimitingFilter(
            ObjectMapper objectMapper,
            Environment environment,
            @Value("${app.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.rate-limit.requests-per-minute:300}") int requestsPerMinute) {
        this(objectMapper, environment, enabled, requestsPerMinute, System::nanoTime);
    }

    RateLimitingFilter(
            ObjectMapper objectMapper,
            Environment environment,
            boolean enabled,
            int requestsPerMinute,
            LongSupplier nanoTimeSupplier) {
        this.objectMapper = objectMapper;
        this.environment = environment;
        this.enabled = enabled;
        this.requestsPerMinute = Math.max(1, requestsPerMinute);
        this.nanoTimeSupplier = nanoTimeSupplier;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        if (!isRateLimitingActive() || isExcludedPath(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        long nowNanos = nanoTimeSupplier.getAsLong();
        cleanupIfNeeded(nowNanos);

        String bucketKey = resolveBucketKey(request);
        TokenBucket bucket = resolveBucket(bucketKey, nowNanos);

        ConsumeResult result = bucket.tryConsume(nowNanos);
        response.setHeader(HEADER_RATE_LIMIT_LIMIT, String.valueOf(requestsPerMinute));

        if (!result.allowed()) {
            log.warn("Rate limit excedido para clave '{}' en ruta '{}'", bucketKey, request.getRequestURI());
            writeTooManyRequestsResponse(request, response);
            return;
        }

        response.setHeader(HEADER_RATE_LIMIT_REMAINING, String.valueOf(result.remaining()));
        filterChain.doFilter(request, response);
    }

    private boolean isRateLimitingActive() {
        if (!enabled) {
            return false;
        }
        if (environment != null
                && !environment.containsProperty("app.rate-limit.enabled")
                && environment.acceptsProfiles(Profiles.of("test"))) {
            return false;
        }
        return true;
    }

    private boolean isExcludedPath(String requestUri) {
        if (requestUri == null) {
            return false;
        }
        return requestUri.equals("/actuator") || requestUri.startsWith("/actuator/");
    }

    private String resolveBucketKey(HttpServletRequest request) {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId != null) {
            return "tenant:" + tenantId;
        }
        return "ip:" + extractClientIp(request);
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            String firstIp = forwardedFor.split(",")[0].trim();
            if (!firstIp.isEmpty()) {
                return firstIp;
            }
        }
        String remoteAddr = request.getRemoteAddr();
        return (remoteAddr != null && !remoteAddr.isBlank()) ? remoteAddr.trim() : "unknown";
    }

    private TokenBucket resolveBucket(String key, long nowNanos) {
        TokenBucket existing = buckets.get(key);
        if (existing != null) {
            return existing;
        }
        if (buckets.size() >= MAX_BUCKETS) {
            evictStaleBuckets(nowNanos);
            if (buckets.size() >= MAX_BUCKETS) {
                buckets.clear();
            }
        }
        return buckets.computeIfAbsent(key, ignored -> new TokenBucket(requestsPerMinute, nowNanos));
    }

    private void cleanupIfNeeded(long nowNanos) {
        long count = requestCounter.incrementAndGet();
        if (count % CLEANUP_INTERVAL_REQUESTS == 0 || buckets.size() > MAX_BUCKETS) {
            evictStaleBuckets(nowNanos);
        }
    }

    private void evictStaleBuckets(long nowNanos) {
        buckets.entrySet().removeIf(entry -> (nowNanos - entry.getValue().getLastRefillNanos()) > STALE_BUCKET_NANOS);
    }

    private void writeTooManyRequestsResponse(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HEADER_RATE_LIMIT_REMAINING, "0");
        response.setHeader(HEADER_RETRY_AFTER, "60");

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.TOO_MANY_REQUESTS.value())
                .error(HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase())
                .message("Demasiadas peticiones. Por favor, intente nuevamente más tarde.")
                .path(request.getRequestURI())
                .build();

        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }

    int getBucketCount() {
        return buckets.size();
    }

    private record ConsumeResult(boolean allowed, int remaining) {
    }

    private static final class TokenBucket {
        private final int capacity;
        private final double refillRatePerNano;
        private double tokens;
        private volatile long lastRefillNanos;

        private TokenBucket(int capacity, long nowNanos) {
            this.capacity = capacity;
            this.refillRatePerNano = capacity / NANOS_PER_MINUTE;
            this.tokens = capacity;
            this.lastRefillNanos = nowNanos;
        }

        synchronized ConsumeResult tryConsume(long nowNanos) {
            long elapsedNanos = Math.max(0L, nowNanos - lastRefillNanos);
            if (elapsedNanos > 0L) {
                tokens = Math.min(capacity, tokens + elapsedNanos * refillRatePerNano);
                lastRefillNanos = nowNanos;
            }

            if (tokens >= 1.0) {
                tokens -= 1.0;
                return new ConsumeResult(true, (int) Math.floor(tokens));
            }
            return new ConsumeResult(false, 0);
        }

        long getLastRefillNanos() {
            return lastRefillNanos;
        }
    }
}
