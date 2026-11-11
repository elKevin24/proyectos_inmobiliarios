package com.inmobiliaria.terrenos.infrastructure.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.infrastructure.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitingFilterTest {

    private ObjectMapper objectMapper;
    private AtomicLong clockNanos;

    @Mock
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        clockNanos = new AtomicLong(1_000_000_000L);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private RateLimitingFilter createFilter(boolean enabled, int requestsPerMinute, Environment environment) {
        return new RateLimitingFilter(objectMapper, environment, enabled, requestsPerMinute, clockNanos::get);
    }

    @Test
    @DisplayName("Permite peticiones bajo el límite e incluye header X-RateLimit-Remaining decreciente")
    void doFilterInternal_BajoElLimite_PermiteYEnviaHeader() throws ServletException, IOException {
        RateLimitingFilter filter = createFilter(true, 3, null);

        for (int expectedRemaining = 2; expectedRemaining >= 0; expectedRemaining--) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/proyectos");
            request.setRemoteAddr("192.168.1.10");
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilterInternal(request, response, filterChain);

            assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
            assertThat(response.getHeader(RateLimitingFilter.HEADER_RATE_LIMIT_REMAINING))
                    .isEqualTo(String.valueOf(expectedRemaining));
        }

        verify(filterChain, times(3)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Devuelve HTTP 429 JSON estándar cuando se excede el límite")
    void doFilterInternal_ExcedeLimite_Retorna429Json() throws ServletException, IOException {
        RateLimitingFilter filter = createFilter(true, 2, null);

        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/terrenos");
            req.setRemoteAddr("10.0.0.5");
            filter.doFilterInternal(req, new MockHttpServletResponse(), filterChain);
        }

        MockHttpServletRequest blockedRequest = new MockHttpServletRequest("GET", "/api/v1/terrenos");
        blockedRequest.setRemoteAddr("10.0.0.5");
        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();

        filter.doFilterInternal(blockedRequest, blockedResponse, filterChain);

        verify(filterChain, times(2)).doFilter(any(), any());
        assertThat(blockedResponse.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
        assertThat(blockedResponse.getContentType()).startsWith(MediaType.APPLICATION_JSON_VALUE);
        assertThat(blockedResponse.getHeader(RateLimitingFilter.HEADER_RATE_LIMIT_REMAINING)).isEqualTo("0");

        JsonNode body = objectMapper.readTree(blockedResponse.getContentAsString());
        assertThat(body.get("status").asInt()).isEqualTo(429);
        assertThat(body.get("error").asText()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase());
        assertThat(body.get("message").asText()).isNotBlank();
        assertThat(body.get("path").asText()).isEqualTo("/api/v1/terrenos");
    }

    @Test
    @DisplayName("Omite /actuator/health y no consume tokens del bucket")
    void doFilterInternal_ActuatorHealth_Omitido() throws ServletException, IOException {
        RateLimitingFilter filter = createFilter(true, 1, null);

        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
            request.setRemoteAddr("10.0.0.99");
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilterInternal(request, response, filterChain);

            assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
            assertThat(response.getHeader(RateLimitingFilter.HEADER_RATE_LIMIT_REMAINING)).isNull();
        }

        verify(filterChain, times(5)).doFilter(any(), any());
        assertThat(filter.getBucketCount()).isZero();
    }

    @Test
    @DisplayName("Aísla el rate limiting por tenantId cuando TenantContext está presente")
    void doFilterInternal_PorTenant_AislaBuckets() throws ServletException, IOException {
        RateLimitingFilter filter = createFilter(true, 1, null);

        // Tenant 10 consume su único token
        TenantContext.setTenantId(10L);
        MockHttpServletRequest reqTenant10 = new MockHttpServletRequest("GET", "/api/v1/ventas");
        reqTenant10.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse resTenant10 = new MockHttpServletResponse();
        filter.doFilterInternal(reqTenant10, resTenant10, filterChain);
        assertThat(resTenant10.getStatus()).isEqualTo(HttpStatus.OK.value());

        // Tenant 10 excede en la segunda petición
        MockHttpServletResponse resTenant10Blocked = new MockHttpServletResponse();
        filter.doFilterInternal(reqTenant10, resTenant10Blocked, filterChain);
        assertThat(resTenant10Blocked.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());

        // Tenant 20 desde la misma IP sigue teniendo su propio bucket disponible
        TenantContext.setTenantId(20L);
        MockHttpServletRequest reqTenant20 = new MockHttpServletRequest("GET", "/api/v1/ventas");
        reqTenant20.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse resTenant20 = new MockHttpServletResponse();
        filter.doFilterInternal(reqTenant20, resTenant20, filterChain);

        assertThat(resTenant20.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(resTenant20.getHeader(RateLimitingFilter.HEADER_RATE_LIMIT_REMAINING)).isEqualTo("0");
        verify(filterChain, times(2)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Usa la primera IP de X-Forwarded-For cuando TenantContext es null")
    void doFilterInternal_XForwardedFor_SeparaPorIpCliente() throws ServletException, IOException {
        RateLimitingFilter filter = createFilter(true, 1, null);

        MockHttpServletRequest reqIpA = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        reqIpA.setRemoteAddr("172.17.0.2");
        reqIpA.addHeader("X-Forwarded-For", "203.0.113.10, 172.17.0.2");
        filter.doFilterInternal(reqIpA, new MockHttpServletResponse(), filterChain);

        MockHttpServletResponse resIpABlocked = new MockHttpServletResponse();
        filter.doFilterInternal(reqIpA, resIpABlocked, filterChain);
        assertThat(resIpABlocked.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());

        // Otra IP detrás del mismo proxy no debe quedar bloqueada
        MockHttpServletRequest reqIpB = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        reqIpB.setRemoteAddr("172.17.0.2");
        reqIpB.addHeader("X-Forwarded-For", "203.0.113.20, 172.17.0.2");
        MockHttpServletResponse resIpB = new MockHttpServletResponse();
        filter.doFilterInternal(reqIpB, resIpB, filterChain);

        assertThat(resIpB.getStatus()).isEqualTo(HttpStatus.OK.value());
        verify(filterChain, times(2)).doFilter(any(), any());
    }

    @Test
    @DisplayName("Recarga tokens del bucket conforme avanza el tiempo")
    void doFilterInternal_RecargaTokensConElTiempo() throws ServletException, IOException {
        RateLimitingFilter filter = createFilter(true, 2, null);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/clientes");
        request.setRemoteAddr("192.168.10.1");

        filter.doFilterInternal(request, new MockHttpServletResponse(), filterChain);
        filter.doFilterInternal(request, new MockHttpServletResponse(), filterChain);

        MockHttpServletResponse blocked = new MockHttpServletResponse();
        filter.doFilterInternal(request, blocked, filterChain);
        assertThat(blocked.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());

        // Avanzar 30 segundos (a 2 rpm se recarga 1 token)
        clockNanos.addAndGet(TimeUnit.SECONDS.toNanos(30));

        MockHttpServletResponse recovered = new MockHttpServletResponse();
        filter.doFilterInternal(request, recovered, filterChain);
        assertThat(recovered.getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(recovered.getHeader(RateLimitingFilter.HEADER_RATE_LIMIT_REMAINING)).isEqualTo("0");
    }

    @Test
    @DisplayName("Omite rate limiting cuando enabled=false o perfil test sin override explícito")
    void doFilterInternal_DeshabilitadoOPerfilTest_OmiteFiltro() throws ServletException, IOException {
        RateLimitingFilter disabledFilter = createFilter(false, 1, null);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/proyectos");
        MockHttpServletResponse response = new MockHttpServletResponse();

        disabledFilter.doFilterInternal(request, response, filterChain);
        disabledFilter.doFilterInternal(request, response, filterChain);

        Environment testEnv = mock(Environment.class);
        when(testEnv.containsProperty("app.rate-limit.enabled")).thenReturn(false);
        when(testEnv.acceptsProfiles(any(Profiles.class))).thenReturn(true);
        RateLimitingFilter testProfileFilter = createFilter(true, 1, testEnv);

        testProfileFilter.doFilterInternal(request, response, filterChain);
        testProfileFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(4)).doFilter(any(), any());
        verify(testEnv, never()).getProperty(any());
    }
}
