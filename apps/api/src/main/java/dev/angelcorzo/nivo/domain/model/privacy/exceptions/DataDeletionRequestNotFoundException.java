package dev.angelcorzo.nivo.domain.model.privacy.exceptions;

import dev.angelcorzo.nivo.domain.model.commons.exceptions.AppException;

public class DataDeletionRequestNotFoundException extends AppException {
  public DataDeletionRequestNotFoundException(final String message) {
    super(message, 404, "DATA_DELETION_REQUEST_NOT_FOUND");
  }
}
