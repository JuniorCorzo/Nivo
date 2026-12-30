package dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("PhoneNumberNormalizer Tests")
class PhoneNumberNormalizerTest {

  @Test
  @DisplayName("Should strip formatting characters from E.164 Colombian number")
  void shouldStripFormattingFromColombianNumber() {
    final String normalized = PhoneNumberNormalizer.normalize("+57 300-123-4567", "57");

    assertThat(normalized).isEqualTo("573001234567");
  }

  @Test
  @DisplayName("Should prepend default country code to 10-digit Colombian mobile number")
  void shouldPrependDefaultCountryCodeToLocalColombianMobile() {
    final String normalized = PhoneNumberNormalizer.normalize("3001234567", "57");

    assertThat(normalized).isEqualTo("573001234567");
  }

  @Test
  @DisplayName("Should preserve international E.164 numbers with other country codes")
  void shouldPreserveInternationalNumber() {
    final String normalized = PhoneNumberNormalizer.normalize("+1 (650) 555-1234", "57");

    assertThat(normalized).isEqualTo("16505551234");
  }

  @Test
  @DisplayName("Should not prepend default country code to explicit +3x international 10-digit numbers")
  void shouldPreserveExplicitInternationalNumbersStartingWithThree() {
    final String normalized = PhoneNumberNormalizer.normalize("+32 2 123 4567", "57");

    assertThat(normalized).isEqualTo("3221234567");
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   ", "abc", "12345", "00573001234567", "1234567890123456"})
  @DisplayName("Should reject null, blank, non-numeric, leading-zero, or out-of-range numbers")
  void shouldRejectInvalidPhoneNumbers(final String invalidPhone) {
    assertThatThrownBy(() -> PhoneNumberNormalizer.normalize(invalidPhone, "57"))
      .isInstanceOf(IllegalArgumentException.class);
  }
}
