package dev.angelcorzo.nivo.domain.model.privacy.exceptions;

import dev.angelcorzo.nivo.domain.model.commons.exceptions.AppException;

public class InvalidDeletionRequestException extends AppException {
  public InvalidDeletionRequestException(final String message) {
    super(message, 400, "INVALID_DELETION_REQUEST");
  }
}
