package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import dev.angelcorzo.nivo.infrastructure.adapter.metrics.BackendOperationsMetricsManager;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
public class PublicApiRateLimitFilter extends OncePerRequestFilter {
  private static final Pattern IP_PATTERN = Pattern.compile("^[0-9a-fA-F:.]+$");

  private final TokenBucketRateLimiter rateLimiter;
  private final BackendOperationsMetricsManager metricsManager;

  @Override
  protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response,
    final FilterChain filterChain) throws ServletException, IOException {

    final String uri = request.getRequestURI();
    if (!isPublicApi(uri)) {
      filterChain.doFilter(request, response);
      return;
    }

    final String clientIp = resolveClientIp(request);
    final boolean allowed = rateLimiter.tryConsume(clientIp);

    response.setHeader("X-RateLimit-Limit", "60");

    if (allowed) {
      final long remaining = rateLimiter.getRemainingTokens(clientIp);
      response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));
      filterChain.doFilter(request, response);
    } else {
      final long retryAfter = rateLimiter.getSecondsUntilRefill(clientIp);
      response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
      response.setHeader("Retry-After", String.valueOf(retryAfter));
      response.setHeader("X-RateLimit-Remaining", "0");
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);

      metricsManager.recordPublicAvailabilityRateLimited();
      metricsManager.recordPublicAvailabilityRequest(HttpStatus.TOO_MANY_REQUESTS.value());

      response.getWriter()
        .write(
          """
            {"error":"Too Many Requests","message":"Rate limit of 60 requests per minute exceeded. Please try again later."}
            """);
    }
  }

  private boolean isPublicApi(final String uri) {
    return uri.contains("/public/parkings/") || uri.startsWith("/public/") || uri.contains("/api/v1/public/");
  }

  private String resolveClientIp(final HttpServletRequest request) {
    final String remoteAddr = request.getRemoteAddr();
    if (isTrustedProxy(remoteAddr)) {
      final String cfConnectingIp = request.getHeader("CF-Connecting-IP");
      if (cfConnectingIp != null && !cfConnectingIp.isBlank()) {
        final String trimmed = cfConnectingIp.trim();
        if (trimmed.length() <= 45 && IP_PATTERN.matcher(trimmed).matches()) {
          return trimmed;
        }
      }
    }
    return remoteAddr != null && !remoteAddr.isBlank() ? remoteAddr : "unknown";
  }

  private boolean isTrustedProxy(final String remoteAddr) {
    if (remoteAddr == null || remoteAddr.isBlank() || !IP_PATTERN.matcher(remoteAddr).matches()) {
      return false;
    }
    try {
      final InetAddress addr = InetAddress.getByName(remoteAddr);
      return addr.isLoopbackAddress() || addr.isSiteLocalAddress() || addr.isLinkLocalAddress();
    } catch (UnknownHostException e) {
      return false;
    }
  }
}
