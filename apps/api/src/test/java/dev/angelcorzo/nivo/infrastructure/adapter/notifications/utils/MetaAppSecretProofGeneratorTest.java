package dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("MetaAppSecretProofGenerator Tests")
class MetaAppSecretProofGeneratorTest {

  @Test
  @DisplayName("Should generate standard HMAC-SHA256 hex digest for appsecret_proof")
  void shouldGenerateValidHmacSha256Hex() {
    final Optional<String> proof = MetaAppSecretProofGenerator.generate(
      "The quick brown fox jumps over the lazy dog",
      "key");

    assertThat(proof).contains("f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8");
  }

  @Test
  @DisplayName("Should return empty Optional when appSecret or accessToken is blank")
  void shouldReturnEmptyWhenMissingInputs() {
    assertThat(MetaAppSecretProofGenerator.generate("token", null)).isEmpty();
    assertThat(MetaAppSecretProofGenerator.generate("token", "   ")).isEmpty();
    assertThat(MetaAppSecretProofGenerator.generate(null, "secret")).isEmpty();
    assertThat(MetaAppSecretProofGenerator.generate("", "secret")).isEmpty();
  }
}
