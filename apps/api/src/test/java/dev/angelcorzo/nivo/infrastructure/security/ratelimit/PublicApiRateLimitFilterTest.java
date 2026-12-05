package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.infrastructure.adapter.metrics.BackendOperationsMetricsManager;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@DisplayName("PublicApiRateLimitFilter Unit Tests")
class PublicApiRateLimitFilterTest {

  private TokenBucketRateLimiter rateLimiter;
  private BackendOperationsMetricsManager metricsManager;
  private PublicApiRateLimitFilter filter;
  private FilterChain filterChain;

  @BeforeEach
  void setUp() {
    rateLimiter = mock(TokenBucketRateLimiter.class);
    metricsManager = mock(BackendOperationsMetricsManager.class);
    filter = new PublicApiRateLimitFilter(rateLimiter, metricsManager, "");
    filterChain = mock(FilterChain.class);
  }

  @Test
  @DisplayName("Should pass through non-public requests without consuming rate limit tokens")
  void shouldPassThroughNonPublicRequests() throws Exception {
    final String[] nonPublicPaths = {"/api/v1/private/data", "/api/actuator/health"};

    for (final String path : nonPublicPaths) {
      final MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
      final MockHttpServletResponse response = new MockHttpServletResponse();

      filter.doFilterInternal(request, response, filterChain);

      verify(filterChain).doFilter(request, response);
    }

    verifyNoInteractions(rateLimiter);
  }

  @Test
  @DisplayName("Should ignore CF-Connecting-IP when trusted proxy allowlist is empty")
  void shouldIgnoreCfConnectingIpWhenAllowlistEmpty() throws Exception {
    final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/public/simulator/calculate");
    request.setRemoteAddr("10.0.0.2");
    request.addHeader("CF-Connecting-IP", "203.0.113.195");
    final MockHttpServletResponse response = new MockHttpServletResponse();

    when(rateLimiter.consume("10.0.0.2")).thenReturn(RateLimitDecision.allowed(59L));

    filter.doFilterInternal(request, response, filterChain);

    verify(rateLimiter).consume("10.0.0.2");
    verify(rateLimiter, never()).consume("203.0.113.195");
    assertThat(response.getHeader("X-RateLimit-Limit")).isEqualTo("60");
    assertThat(response.getHeader("X-RateLimit-Remaining")).isEqualTo("59");
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should trust CF-Connecting-IP only from exact allowlisted proxy IP")
  void shouldTrustCfConnectingIpFromExactAllowlistedProxy() throws Exception {
    final PublicApiRateLimitFilter allowlistedFilter = new PublicApiRateLimitFilter(
      rateLimiter, metricsManager, "10.0.0.2");

    final MockHttpServletRequest trustedReq = new MockHttpServletRequest("GET", "/public/simulator/calculate");
    trustedReq.setRemoteAddr("10.0.0.2");
    trustedReq.addHeader("CF-Connecting-IP", "203.0.113.195");
    final MockHttpServletResponse trustedRes = new MockHttpServletResponse();

    when(rateLimiter.consume("203.0.113.195")).thenReturn(RateLimitDecision.allowed(59L));

    allowlistedFilter.doFilterInternal(trustedReq, trustedRes, filterChain);

    verify(rateLimiter).consume("203.0.113.195");
    verify(filterChain).doFilter(trustedReq, trustedRes);

    final MockHttpServletRequest untrustedReq = new MockHttpServletRequest("GET", "/public/simulator/calculate");
    untrustedReq.setRemoteAddr("10.0.0.3");
    untrustedReq.addHeader("CF-Connecting-IP", "203.0.113.195");
    final MockHttpServletResponse untrustedRes = new MockHttpServletResponse();

    when(rateLimiter.consume("10.0.0.3")).thenReturn(RateLimitDecision.allowed(59L));

    allowlistedFilter.doFilterInternal(untrustedReq, untrustedRes, filterChain);

    verify(rateLimiter).consume("10.0.0.3");
  }

  @Test
  @DisplayName("Should trust CF-Connecting-IP from CIDR allowlisted proxy")
  void shouldTrustCfConnectingIpFromCidrAllowlistedProxy() throws Exception {
    final PublicApiRateLimitFilter cidrFilter = new PublicApiRateLimitFilter(
      rateLimiter, metricsManager, "172.18.0.0/16");

    final MockHttpServletRequest trustedReq = new MockHttpServletRequest("GET", "/public/parkings/1/availability");
    trustedReq.setRemoteAddr("172.18.0.5");
    trustedReq.addHeader("CF-Connecting-IP", "198.51.100.1");
    final MockHttpServletResponse trustedRes = new MockHttpServletResponse();

    when(rateLimiter.consume("198.51.100.1")).thenReturn(RateLimitDecision.allowed(59L));

    cidrFilter.doFilterInternal(trustedReq, trustedRes, filterChain);

    verify(rateLimiter).consume("198.51.100.1");

    final MockHttpServletRequest untrustedReq = new MockHttpServletRequest("GET", "/public/parkings/1/availability");
    untrustedReq.setRemoteAddr("172.19.0.5");
    untrustedReq.addHeader("CF-Connecting-IP", "198.51.100.1");
    final MockHttpServletResponse untrustedRes = new MockHttpServletResponse();

    when(rateLimiter.consume("172.19.0.5")).thenReturn(RateLimitDecision.allowed(59L));

    cidrFilter.doFilterInternal(untrustedReq, untrustedRes, filterChain);

    verify(rateLimiter).consume("172.19.0.5");
  }

  @Test
  @DisplayName("Should fallback to remote address when CF-Connecting-IP is malformed even from trusted proxy")
  void shouldFallbackToRemoteAddrWhenCfConnectingIpInvalid() throws Exception {
    final PublicApiRateLimitFilter allowlistedFilter = new PublicApiRateLimitFilter(
      rateLimiter, metricsManager, "192.168.1.50");
    final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/public/parkings/availability");
    request.addHeader("CF-Connecting-IP", "invalid!ip<script>");
    request.setRemoteAddr("192.168.1.50");
    final MockHttpServletResponse response = new MockHttpServletResponse();

    when(rateLimiter.consume("192.168.1.50")).thenReturn(RateLimitDecision.allowed(58L));

    allowlistedFilter.doFilterInternal(request, response, filterChain);

    assertThat(response.getHeader("X-RateLimit-Limit")).isEqualTo("60");
    assertThat(response.getHeader("X-RateLimit-Remaining")).isEqualTo("58");
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should use unknown when remote address is missing")
  void shouldUseUnknownWhenNoIpAvailable() throws Exception {
    final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/public/ping");
    request.setRemoteAddr("");
    final MockHttpServletResponse response = new MockHttpServletResponse();

    when(rateLimiter.consume("unknown")).thenReturn(RateLimitDecision.allowed(60L));

    filter.doFilterInternal(request, response, filterChain);

    verify(rateLimiter).consume("unknown");
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should block and return 429 Too Many Requests when rate limit is exceeded")
  void shouldReturn429WhenRateLimitExceeded() throws Exception {
    final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/public/simulator/calculate");
    request.setRemoteAddr("10.0.0.1");
    final MockHttpServletResponse response = new MockHttpServletResponse();

    when(rateLimiter.consume("10.0.0.1")).thenReturn(RateLimitDecision.rejected(30L));

    filter.doFilterInternal(request, response, filterChain);

    assertThat(response.getStatus()).isEqualTo(429);
    assertThat(response.getHeader("Retry-After")).isEqualTo("30");
    assertThat(response.getHeader("X-RateLimit-Remaining")).isEqualTo("0");
    assertThat(response.getContentAsString()).contains("Too Many Requests");
    verify(metricsManager).recordPublicAvailabilityRateLimited();
    verify(filterChain, never()).doFilter(request, response);
  }

  @Test
  @DisplayName("Should return 503 Service Unavailable when rate limiter backend is unavailable")
  void shouldReturn503WhenBackendUnavailable() throws Exception {
    final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/public/simulator/calculate");
    request.setRemoteAddr("10.0.0.1");
    final MockHttpServletResponse response = new MockHttpServletResponse();

    when(rateLimiter.consume("10.0.0.1")).thenReturn(RateLimitDecision.unavailable(30L));

    filter.doFilterInternal(request, response, filterChain);

    assertThat(response.getStatus()).isEqualTo(503);
    assertThat(response.getHeader("Retry-After")).isEqualTo("30");
    assertThat(response.getHeader("X-RateLimit-Remaining")).isEqualTo("0");
    assertThat(response.getContentAsString()).contains("Service Unavailable");
    verify(metricsManager).recordPublicAvailabilityRequest(503);
    verify(filterChain, never()).doFilter(request, response);
  }

  @Test
  @DisplayName("Should rate limit all /public routes with or without /api context path")
  void shouldRateLimitAllPublicRoutesWithContextPath() throws Exception {
    final String[] publicPaths = {
      "/api/public/config",
      "/api/public/simulator/calculate",
      "/api/public/tickets/123",
      "/api/public/parkings/1/availability",
      "/api/v1/public/ping",
      "/public/config"
    };

    for (final String path : publicPaths) {
      final TokenBucketRateLimiter localLimiter = mock(TokenBucketRateLimiter.class);
      final PublicApiRateLimitFilter localFilter = new PublicApiRateLimitFilter(
        localLimiter, metricsManager, "");
      final MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
      request.setRemoteAddr("10.0.0.1");
      final MockHttpServletResponse response = new MockHttpServletResponse();

      when(localLimiter.consume("10.0.0.1")).thenReturn(RateLimitDecision.allowed(59L));

      localFilter.doFilterInternal(request, response, filterChain);

      verify(localLimiter).consume("10.0.0.1");
      assertThat(response.getHeader("X-RateLimit-Limit")).isEqualTo("60");
    }
  }
}
