package dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils;

import dev.angelcorzo.nivo.domain.model.commons.notifications.exceptions.InvalidPhoneNumberException;
import java.util.regex.Pattern;

/**
 * Normalizes and validates Colombian mobile phone numbers to digits-only E.164 format required by Meta WhatsApp Cloud
 * API.
 */
public final class PhoneNumberNormalizer {

  private static final String COLOMBIA_COUNTRY_CODE = "57";
  private static final Pattern ALLOWED_FORMAT_PATTERN = Pattern.compile("^\\+?[0-9]+$");
  private static final Pattern LOCAL_COLOMBIAN_MOBILE_PATTERN = Pattern.compile("^3[0-9]{9}$");
  private static final Pattern E164_COLOMBIAN_MOBILE_PATTERN = Pattern.compile("^573[0-9]{9}$");
  private static final Pattern COLOMBIA_COUNTRY_CODE_PATTERN = Pattern.compile("^\\+?57$");

  private PhoneNumberNormalizer() {
    throw new UnsupportedOperationException("Utility class");
  }

  /**
   * Normalizes a raw Colombian mobile phone number to E.164 digits without a leading {@code +}.
   *
   * <p>
   * Accepts only an optional leading {@code +} followed by ASCII digits ({@code 0-9}). Rejects extensions, letters,
   * whitespace, misplaced {@code +} signs, symbols, non-Colombian country codes, and invalid lengths instead of
   * silently stripping characters. Local 10-digit mobiles starting with {@code 3} require a valid Colombian
   * {@code defaultCountryCode} ({@code "57"} or {@code "+57"}).
   *
   * @param rawPhone
   *          raw recipient phone number
   * @param defaultCountryCode
   *          Colombian country calling code ({@code "57"} or {@code "+57"})
   * @return 12-digit Colombian E.164 phone number ({@code 573XXXXXXXXX})
   * @throws InvalidPhoneNumberException
   *           if the input is malformed, not a valid Colombian mobile number, or lacks a valid Colombian default
   *           country code for a local number
   */
  public static String normalize(final String rawPhone, final String defaultCountryCode) {
    if (rawPhone == null || rawPhone.isBlank()) {
      throw new InvalidPhoneNumberException("Recipient phone number must not be blank");
    }

    final String trimmed = rawPhone.trim();
    if (!ALLOWED_FORMAT_PATTERN.matcher(trimmed).matches()) {
      throw new InvalidPhoneNumberException(
        "Recipient phone number may only contain an optional leading '+' and digits");
    }

    final boolean hasInternationalPrefix = trimmed.startsWith("+");
    final String digits = hasInternationalPrefix ? trimmed.substring(1) : trimmed;

    if (E164_COLOMBIAN_MOBILE_PATTERN.matcher(digits).matches()) {
      return digits;
    }

    if (!hasInternationalPrefix && LOCAL_COLOMBIAN_MOBILE_PATTERN.matcher(digits).matches()) {
      if (defaultCountryCode == null
        || !COLOMBIA_COUNTRY_CODE_PATTERN.matcher(defaultCountryCode.trim()).matches()) {
        throw new InvalidPhoneNumberException("Default country code must be a valid Colombian calling code (57)");
      }
      return COLOMBIA_COUNTRY_CODE + digits;
    }

    throw new InvalidPhoneNumberException("Recipient phone number must be a valid Colombian mobile number");
  }
}
