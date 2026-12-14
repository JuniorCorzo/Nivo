package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

import dev.angelcorzo.nivo.infrastructure.adapter.metrics.BackendOperationsMetricsManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Servlet filter enforcing per-IP token-bucket rate limiting (60 requests/minute) on public API endpoints
 * ({@code /public/*}, {@code /api/public/*}, {@code /api/v1/public/*}).
 *
 * <p>
 * Ordered at {@code Ordered.HIGHEST_PRECEDENCE + 10} so it runs immediately after CORS handling and before Spring
 * Security chains. Trusts {@code CF-Connecting-IP} only when the immediate remote peer matches a configured
 * {@code nivo.ratelimit.trusted-proxies} CIDR or IP; otherwise falls back to {@code request.getRemoteAddr()}.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class PublicApiRateLimitFilter extends OncePerRequestFilter {
  private static final Pattern IP_PATTERN = Pattern.compile("^[0-9a-fA-F:.]+$");

  private final TokenBucketRateLimiter rateLimiter;
  private final BackendOperationsMetricsManager metricsManager;
  private final List<TrustedProxyMatcher> trustedProxies;

  @Autowired
  public PublicApiRateLimitFilter(
    final TokenBucketRateLimiter rateLimiter,
    final BackendOperationsMetricsManager metricsManager,
    @Value("${nivo.ratelimit.trusted-proxies:}") final String trustedProxiesConfig) {
    this.rateLimiter = rateLimiter;
    this.metricsManager = metricsManager;
    this.trustedProxies = parseTrustedProxies(trustedProxiesConfig);
  }

  public PublicApiRateLimitFilter(
    final TokenBucketRateLimiter rateLimiter,
    final BackendOperationsMetricsManager metricsManager) {
    this(rateLimiter, metricsManager, "");
  }

  @Override
  protected void doFilterInternal(
    final HttpServletRequest request,
    final HttpServletResponse response,
    final FilterChain filterChain) throws ServletException, IOException {

    final String uri = request.getRequestURI();
    if (!isPublicApi(uri)) {
      filterChain.doFilter(request, response);
      return;
    }

    final String clientIp = resolveClientIp(request);
    final RateLimitDecision decision = rateLimiter.consume(clientIp);

    response.setHeader("X-RateLimit-Limit", "60");

    if (decision.backendUnavailable()) {
      response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
      response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
      response.setHeader("X-RateLimit-Remaining", "0");
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
      metricsManager.recordPublicAvailabilityRequest(HttpStatus.SERVICE_UNAVAILABLE.value());
      response.getWriter()
        .write(
          """
            {"error":"Service Unavailable","message":"Rate limiter temporarily unavailable. Please try again later."}
            """);
      return;
    }

    if (decision.allowed()) {
      response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remainingTokens()));
      filterChain.doFilter(request, response);
      return;
    }

    response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
    response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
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

  private boolean isPublicApi(final String uri) {
    return uri != null
      && (uri.startsWith("/public/")
        || uri.startsWith("/api/public/")
        || uri.startsWith("/api/v1/public/"));
  }

  private String resolveClientIp(final HttpServletRequest request) {
    final String remoteAddr = request.getRemoteAddr();
    if (isTrustedProxy(remoteAddr)) {
      final String cfConnectingIp = request.getHeader("CF-Connecting-IP");
      final String validIp = parseValidIp(cfConnectingIp);
      if (validIp != null) {
        return validIp;
      }
    }
    return remoteAddr != null && !remoteAddr.isBlank() ? remoteAddr : "unknown";
  }

  private boolean isTrustedProxy(final String remoteAddr) {
    final String validRemote = parseValidIp(remoteAddr);
    if (validRemote == null || this.trustedProxies.isEmpty()) {
      return false;
    }
    try {
      final byte[] remoteBytes = InetAddress.getByName(validRemote).getAddress();
      for (final TrustedProxyMatcher matcher : this.trustedProxies) {
        if (matcher.matches(remoteBytes)) {
          return true;
        }
      }
      return false;
    } catch (UnknownHostException ex) {
      return false;
    }
  }

  private static String parseValidIp(final String rawIp) {
    if (rawIp == null || rawIp.isBlank()) {
      return null;
    }
    final String trimmed = rawIp.trim();
    if (trimmed.length() > 45 || !IP_PATTERN.matcher(trimmed).matches()) {
      return null;
    }
    try {
      InetAddress.getByName(trimmed);
      return trimmed;
    } catch (UnknownHostException ex) {
      return null;
    }
  }

  private static List<TrustedProxyMatcher> parseTrustedProxies(final String config) {
    if (config == null || config.isBlank()) {
      return List.of();
    }
    final List<TrustedProxyMatcher> matchers = new ArrayList<>();
    final String[] entries = config.split(",");
    for (final String rawEntry : entries) {
      final String entry = rawEntry.trim();
      if (entry.isEmpty()) {
        continue;
      }
      final TrustedProxyMatcher matcher = TrustedProxyMatcher.parse(entry);
      if (matcher != null) {
        matchers.add(matcher);
      }
    }
    return List.copyOf(matchers);
  }

  private record TrustedProxyMatcher(byte[] networkBytes, int prefixBits) {

    static TrustedProxyMatcher parse(final String entry) {
      final int slashIndex = entry.indexOf('/');
      final String ipPart = slashIndex >= 0 ? entry.substring(0, slashIndex).trim() : entry;
      final String validIp = parseValidIp(ipPart);
      if (validIp == null) {
        return null;
      }
      try {
        final byte[] bytes = InetAddress.getByName(validIp).getAddress();
        final int maxBits = bytes.length * 8;
        final int prefixBits = slashIndex >= 0
          ? Integer.parseInt(entry.substring(slashIndex + 1).trim())
          : maxBits;
        if (prefixBits < 0 || prefixBits > maxBits) {
          return null;
        }
        return new TrustedProxyMatcher(bytes, prefixBits);
      } catch (UnknownHostException | NumberFormatException ex) {
        return null;
      }
    }

    boolean matches(final byte[] candidateBytes) {
      if (candidateBytes.length != this.networkBytes.length) {
        return false;
      }
      final int fullBytes = this.prefixBits / 8;
      for (int i = 0; i < fullBytes; i++) {
        if (candidateBytes[i] != this.networkBytes[i]) {
          return false;
        }
      }
      final int remainingBits = this.prefixBits % 8;
      if (remainingBits == 0) {
        return true;
      }
      final int mask = 0xFF << (8 - remainingBits);
      return (candidateBytes[fullBytes] & mask) == (this.networkBytes[fullBytes] & mask);
    }

    @Override
    public boolean equals(final Object obj) {
      if (this == obj) {
        return true;
      }
      if (!(obj instanceof TrustedProxyMatcher other)) {
        return false;
      }
      return this.prefixBits == other.prefixBits && Arrays.equals(this.networkBytes, other.networkBytes);
    }

    @Override
    public int hashCode() {
      return Objects.hash(Arrays.hashCode(this.networkBytes), this.prefixBits);
    }

    @Override
    public String toString() {
      return "TrustedProxyMatcher[networkBytes=" + Arrays.toString(this.networkBytes)
        + ", prefixBits=" + this.prefixBits + "]";
    }
  }
}
