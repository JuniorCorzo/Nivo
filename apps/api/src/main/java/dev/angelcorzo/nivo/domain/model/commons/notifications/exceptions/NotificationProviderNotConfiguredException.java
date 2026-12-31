package dev.angelcorzo.nivo.domain.model.commons.notifications.exceptions;

import dev.angelcorzo.nivo.domain.model.commons.exceptions.AppException;

/**
 * Thrown when a notification channel is invoked without a configured provider implementation.
 *
 * <p>
 * <strong>Layer:</strong> Domain
 *
 * @author Angel Corzo
 * @since 1.0.0
 */
public class NotificationProviderNotConfiguredException extends AppException {
  private static final int STATUS = 501;
  private static final String CODE = "NOTIFICATION_PROVIDER_NOT_CONFIGURED";

  /**
   * Creates an exception indicating that the requested notification provider is not configured.
   *
   * @param message
   *          Details identifying the unconfigured channel or provider.
   */
  public NotificationProviderNotConfiguredException(final String message) {
    super(message, STATUS, CODE);
  }
}
