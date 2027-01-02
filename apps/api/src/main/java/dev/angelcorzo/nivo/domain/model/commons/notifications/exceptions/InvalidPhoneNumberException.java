package dev.angelcorzo.nivo.domain.model.commons.notifications.exceptions;

import dev.angelcorzo.nivo.domain.model.commons.exceptions.AppException;

/**
 * Thrown when a notification recipient phone number or default country code is invalid.
 *
 * <p>
 * <strong>Layer:</strong> Domain
 *
 * @author Angel Corzo
 * @since 1.0.0
 */
public class InvalidPhoneNumberException extends AppException {
  private static final int STATUS = 400;
  private static final String CODE = "INVALID_PHONE_NUMBER";

  /**
   * Creates an exception indicating that the provided phone number or country code is invalid.
   *
   * @param message
   *          Details describing the validation failure.
   */
  public InvalidPhoneNumberException(final String message) {
    super(message, STATUS, CODE);
  }
}
