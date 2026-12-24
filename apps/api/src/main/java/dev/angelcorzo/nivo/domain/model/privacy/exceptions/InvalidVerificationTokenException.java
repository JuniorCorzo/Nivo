package dev.angelcorzo.nivo.domain.model.privacy.exceptions;

import dev.angelcorzo.nivo.domain.model.commons.exceptions.AppException;

public class InvalidVerificationTokenException extends AppException {
  public InvalidVerificationTokenException(final String message) {
    super(message, 400, "INVALID_VERIFICATION_TOKEN");
  }
}
