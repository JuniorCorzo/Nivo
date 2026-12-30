package dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Generates Meta Graph API {@code appsecret_proof} HMAC-SHA256 signatures when an app secret is configured.
 */
public final class MetaAppSecretProofGenerator {

  private static final String HMAC_SHA256_ALGORITHM = "HmacSHA256";

  private MetaAppSecretProofGenerator() {
    throw new UnsupportedOperationException("Utility class");
  }

  /**
   * Computes the lowercase hexadecimal HMAC-SHA256 digest of {@code accessToken} keyed by {@code appSecret}.
   *
   * @param accessToken
   *          Meta System User access token
   * @param appSecret
   *          optional Meta App Secret
   * @return hex digest if both inputs are present, or {@link Optional#empty()} when disabled
   */
  public static Optional<String> generate(final String accessToken, final String appSecret) {
    if (accessToken == null || accessToken.isBlank() || appSecret == null || appSecret.isBlank()) {
      return Optional.empty();
    }

    try {
      final Mac mac = Mac.getInstance(HMAC_SHA256_ALGORITHM);
      final SecretKeySpec secretKeySpec = new SecretKeySpec(
        appSecret.getBytes(StandardCharsets.UTF_8),
        HMAC_SHA256_ALGORITHM);
      mac.init(secretKeySpec);
      final byte[] digest = mac.doFinal(accessToken.getBytes(StandardCharsets.UTF_8));
      return Optional.of(HexFormat.of().formatHex(digest));
    } catch (final GeneralSecurityException ex) {
      throw new IllegalStateException("Failed to compute Meta appsecret_proof", ex);
    }
  }
}
