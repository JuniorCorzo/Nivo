package dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.angelcorzo.nivo.domain.model.commons.notifications.exceptions.InvalidPhoneNumberException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("PhoneNumberNormalizer Tests")
class PhoneNumberNormalizerTest {

  @Test
  @DisplayName("Should strip leading plus from E.164 Colombian mobile number")
  void shouldNormalizeExplicitColombianNumber() {
    final String normalized = PhoneNumberNormalizer.normalize("+573001234567", "57");

    assertThat(normalized).isEqualTo("573001234567");
  }

  @Test
  @DisplayName("Should accept 12-digit Colombian mobile number with or without configured country code")
  void shouldAcceptTwelveDigitColombianMobile() {
    assertThat(PhoneNumberNormalizer.normalize("573001234567", "57")).isEqualTo("573001234567");
    assertThat(PhoneNumberNormalizer.normalize("+573001234567", null)).isEqualTo("573001234567");
    assertThat(PhoneNumberNormalizer.normalize("+573001234567", "   ")).isEqualTo("573001234567");
  }

  @Test
  @DisplayName("Should prepend Colombian country code to 10-digit local mobile number")
  void shouldPrependCountryCodeToLocalColombianMobile() {
    assertThat(PhoneNumberNormalizer.normalize("3001234567", "57")).isEqualTo("573001234567");
    assertThat(PhoneNumberNormalizer.normalize("3001234567", "+57")).isEqualTo("573001234567");
    assertThat(PhoneNumberNormalizer.normalize(" 3001234567 ", " 57 ")).isEqualTo("573001234567");
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {
    "   ",
    "abc",
    "+",
    "12345",
    "00573001234567",
    "+0573001234567",
    "+3001234567",
    "2025550123",
    "+16505551234",
    "+3221234567",
    "5730012345678",
    "+57 3001234567",
    "+57 300-123-4567",
    "300-123-4567",
    "+57 (300) 1234567",
    "+573001234567ext89",
    "+57 3001234567 ext 89",
    "+573001234567#89",
    "+573001234567;123",
    "57+3001234567",
    "++573001234567"
  })
  @DisplayName("Should reject malformed, formatted, extension-bearing, or non-Colombian numbers")
  void shouldRejectInvalidPhoneNumbers(final String invalidPhone) {
    assertThatThrownBy(() -> PhoneNumberNormalizer.normalize(invalidPhone, "57"))
      .isInstanceOf(InvalidPhoneNumberException.class)
      .extracting("status", "code")
      .containsExactly(400, "INVALID_PHONE_NUMBER");
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   ", "0", "1", "057", "570", "57a", "++57", "+ 57", "abc", "+"})
  @DisplayName("Should reject local mobile numbers when default country code is missing or not Colombia")
  void shouldRejectLocalMobileWithInvalidCountryCode(final String invalidCountryCode) {
    assertThatThrownBy(() -> PhoneNumberNormalizer.normalize("3001234567", invalidCountryCode))
      .isInstanceOf(InvalidPhoneNumberException.class)
      .extracting("status", "code")
      .containsExactly(400, "INVALID_PHONE_NUMBER");
  }
}
