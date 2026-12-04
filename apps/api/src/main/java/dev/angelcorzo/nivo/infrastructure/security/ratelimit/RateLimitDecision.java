package dev.angelcorzo.nivo.infrastructure.security.ratelimit;

/**
 * Immutable outcome of a single rate-limit evaluation.
 *
 * @param allowed
 *          whether the request is permitted
 * @param remainingTokens
 *          remaining tokens in the bucket (0 when rejected or unavailable)
 * @param retryAfterSeconds
 *          seconds until next token or circuit probe
 * @param backendUnavailable
 *          true when the distributed rate-limit backend is unreachable
 */
public record RateLimitDecision(
  boolean allowed,
  long remainingTokens,
  long retryAfterSeconds,
  boolean backendUnavailable) {

  public static RateLimitDecision allowed(final long remainingTokens) {
    return new RateLimitDecision(true, Math.max(0L, remainingTokens), 0L, false);
  }

  public static RateLimitDecision rejected(final long retryAfterSeconds) {
    return new RateLimitDecision(false, 0L, Math.max(1L, retryAfterSeconds), false);
  }

  public static RateLimitDecision unavailable(final long retryAfterSeconds) {
    return new RateLimitDecision(false, 0L, Math.max(1L, retryAfterSeconds), true);
  }
}
