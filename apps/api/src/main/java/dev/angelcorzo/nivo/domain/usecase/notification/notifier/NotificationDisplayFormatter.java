package dev.angelcorzo.nivo.domain.usecase.notification.notifier;

import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentsMethods;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

/**
 * Formats domain notification values into human-readable Spanish strings for email and WhatsApp templates.
 */
final class NotificationDisplayFormatter {

  private static final ZoneId BOGOTA_ZONE = ZoneId.of("America/Bogota");
  private static final DateTimeFormatter DISPLAY_DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
  private static final int TICKET_CODE_LENGTH = 8;

  private NotificationDisplayFormatter() {
    throw new UnsupportedOperationException("Utility class");
  }

  static String formatDateTime(final OffsetDateTime dateTime) {
    if (dateTime == null) {
      return null;
    }
    return dateTime.atZoneSameInstant(BOGOTA_ZONE).format(DISPLAY_DATE_TIME);
  }

  static String formatTicketNumber(final UUID ticketId) {
    if (ticketId == null) {
      return null;
    }
    final String raw = ticketId.toString();
    final int length = Math.min(TICKET_CODE_LENGTH, raw.length());
    return "TCK-" + raw.substring(0, length).toUpperCase(Locale.ROOT);
  }

  static String formatPaymentMethod(final PaymentsMethods method) {
    if (method == null) {
      return null;
    }
    return switch (method) {
      case EFFECTIVE -> "Efectivo";
      case PAY_LINK -> "Link de pago";
    };
  }
}
