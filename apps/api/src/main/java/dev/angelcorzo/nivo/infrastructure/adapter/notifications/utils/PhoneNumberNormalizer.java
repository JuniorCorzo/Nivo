package dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils;

import java.util.regex.Pattern;

/**
 * Normalizes and validates recipient phone numbers to digits-only E.164 format required by Meta WhatsApp Cloud API.
 */
public final class PhoneNumberNormalizer {

  private static final Pattern NON_DIGITS = Pattern.compile("\\D+");
  private static final int MIN_E164_DIGITS = 10;
  private static final int MAX_E164_DIGITS = 15;
  private static final int COLOMBIAN_LOCAL_MOBILE_LENGTH = 10;

  private PhoneNumberNormalizer() {
    throw new UnsupportedOperationException("Utility class");
  }

  /**
   * Normalizes a raw phone number to E.164 digits without a leading {@code +}.
   *
   * <p>
   * Local 10-digit mobile numbers starting with {@code 3} receive the configured {@code defaultCountryCode} prefix
   * (e.g. {@code 57} for Colombia).
   *
   * @param rawPhone
   *          raw recipient phone number
   * @param defaultCountryCode
   *          numeric country calling code (e.g. {@code "57"})
   * @return digits-only E.164 phone number
   * @throws IllegalArgumentException
   *           if the input is blank or cannot be normalized to a valid E.164 number
   */
  public static String normalize(final String rawPhone, final String defaultCountryCode) {
    if (rawPhone == null || rawPhone.isBlank()) {
      throw new IllegalArgumentException("Recipient phone number must not be blank");
    }

    final boolean hasExplicitInternationalPrefix = rawPhone.trim().startsWith("+");
    final String digitsOnly = NON_DIGITS.matcher(rawPhone).replaceAll("");
    if (digitsOnly.isEmpty()) {
      throw new IllegalArgumentException("Recipient phone number contains no digits");
    }

    final String normalized = hasExplicitInternationalPrefix
      ? digitsOnly
      : applyDefaultCountryCode(digitsOnly, defaultCountryCode);
    if (normalized.length() < MIN_E164_DIGITS
      || normalized.length() > MAX_E164_DIGITS
      || normalized.charAt(0) == '0') {
      throw new IllegalArgumentException("Recipient phone number is not a valid E.164 number");
    }

    return normalized;
  }

  private static String applyDefaultCountryCode(final String digitsOnly, final String defaultCountryCode) {
    if (digitsOnly.length() != COLOMBIAN_LOCAL_MOBILE_LENGTH || digitsOnly.charAt(0) != '3') {
      return digitsOnly;
    }

    if (defaultCountryCode == null || defaultCountryCode.isBlank()) {
      return digitsOnly;
    }

    final String cleanCountryCode = NON_DIGITS.matcher(defaultCountryCode).replaceAll("");
    if (cleanCountryCode.isEmpty()) {
      return digitsOnly;
    }

    return cleanCountryCode + digitsOnly;
  }
}
