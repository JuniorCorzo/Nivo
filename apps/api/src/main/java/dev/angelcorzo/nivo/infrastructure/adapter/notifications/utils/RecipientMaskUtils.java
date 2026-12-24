package dev.angelcorzo.nivo.infrastructure.adapter.notifications.utils;

import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import java.util.regex.Pattern;

/**
 * Channel-aware PII masking utility for notification recipients in structured logs.
 */
public final class RecipientMaskUtils {

  private static final Pattern NON_DIGITS = Pattern.compile("\\D+");
  private static final String WILDCARD = "***";
  private static final int VISIBLE_PHONE_SUFFIX_LENGTH = 4;

  private RecipientMaskUtils() {
    throw new UnsupportedOperationException("Utility class");
  }

  /**
   * Masks a recipient identifier according to the delivery channel.
   *
   * @param recipient
   *          raw email address or phone number
   * @param channel
   *          notification delivery channel
   * @return masked recipient string safe for logging
   */
  public static String mask(final String recipient, final NotificationsChannel channel) {
    if (recipient == null || recipient.isBlank()) {
      return WILDCARD;
    }

    if (channel == NotificationsChannel.WHATSAPP) {
      return maskPhone(recipient);
    }

    return EmailMaskUtils.mask(recipient);
  }

  private static String maskPhone(final String phone) {
    final String digits = NON_DIGITS.matcher(phone).replaceAll("");
    if (digits.length() <= VISIBLE_PHONE_SUFFIX_LENGTH) {
      return WILDCARD;
    }

    return WILDCARD + digits.substring(digits.length() - VISIBLE_PHONE_SUFFIX_LENGTH);
  }
}
