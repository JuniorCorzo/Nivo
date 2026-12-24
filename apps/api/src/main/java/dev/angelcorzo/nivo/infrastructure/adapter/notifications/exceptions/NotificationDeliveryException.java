package dev.angelcorzo.nivo.infrastructure.adapter.notifications.exceptions;

import dev.angelcorzo.nivo.domain.model.commons.exceptions.AppException;
import lombok.Getter;

@Getter
public class NotificationDeliveryException extends AppException {
  private static final String DEFAULT_ERROR_CODE = "NOTIFICATION_DELIVERY_ERROR";

  private final int statusCode;
  private final String providerName;
  private final boolean retryable;

  public NotificationDeliveryException(final int statusCode, final String providerName, final String message) {
    this(statusCode, providerName, message, isRetryableStatusCode(statusCode), null);
  }

  public NotificationDeliveryException(
    final int statusCode, final String providerName, final String message, final Throwable cause) {
    this(statusCode, providerName, message, isRetryableStatusCode(statusCode), cause);
  }

  public NotificationDeliveryException(
    final int statusCode,
    final String providerName,
    final String message,
    final boolean retryable,
    final Throwable cause) {
    super(message, statusCode, DEFAULT_ERROR_CODE, cause);
    this.statusCode = statusCode;
    this.providerName = providerName;
    this.retryable = retryable;
  }

  public boolean isRetryable() {
    return this.retryable;
  }

  private static boolean isRetryableStatusCode(final int statusCode) {
    return switch (statusCode) {
      case 429, 500, 502, 503, 504 -> true;
      default -> false;
    };
  }
}
