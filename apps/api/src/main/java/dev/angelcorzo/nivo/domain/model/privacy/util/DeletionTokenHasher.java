package dev.angelcorzo.nivo.domain.model.privacy.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Pure Java utility for generating secure ARCO tracking codes, verification tokens, and SHA-256 hex digests.
 */
public final class DeletionTokenHasher {
  private static final SecureRandom SECURE_RANDOM = new SecureRandom();
  private static final int TOKEN_BYTES = 32;
  private static final int CODE_BYTES = 4;

  private DeletionTokenHasher() {
  }

  public static String generateVerificationToken() {
    final byte[] bytes = new byte[TOKEN_BYTES];
    SECURE_RANDOM.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  public static String generateTrackingCode() {
    final byte[] bytes = new byte[CODE_BYTES];
    SECURE_RANDOM.nextBytes(bytes);
    return "ARCO-" + HexFormat.of().withUpperCase().formatHex(bytes);
  }

  public static String sha256Hex(final String rawToken) {
    try {
      final MessageDigest digest = MessageDigest.getInstance("SHA-256");
      final byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (final NoSuchAlgorithmException ex) {
      throw new IllegalStateException("SHA-256 algorithm is not available", ex);
    }
  }
}
