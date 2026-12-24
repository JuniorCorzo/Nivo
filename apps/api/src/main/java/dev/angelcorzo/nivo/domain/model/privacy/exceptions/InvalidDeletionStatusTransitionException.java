package dev.angelcorzo.nivo.domain.model.privacy.exceptions;

import dev.angelcorzo.nivo.domain.model.commons.exceptions.AppException;

public class InvalidDeletionStatusTransitionException extends AppException {
  public InvalidDeletionStatusTransitionException(final String message) {
    super(message, 409, "INVALID_DELETION_STATUS_TRANSITION");
  }
}
