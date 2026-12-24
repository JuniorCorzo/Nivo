package dev.angelcorzo.nivo.domain.model.privacy;

/**
 * Lifecycle statuses for an ARCO data deletion or anonymization request.
 */
public enum DataDeletionRequestStatus {
  PENDING_VERIFICATION,
  VERIFIED,
  IN_REVIEW,
  COMPLETED,
  REJECTED;

  /**
   * Validates whether an administrative transition from this status to {@code target} is allowed.
   *
   * <p>
   * {@code PENDING_VERIFICATION -> VERIFIED} is exclusively performed through the verification token flow.
   */
  public boolean canTransitionTo(final DataDeletionRequestStatus target) {
    if (target == null) {
      return false;
    }
    return switch (this) {
      case VERIFIED -> target == IN_REVIEW || target == COMPLETED || target == REJECTED;
      case IN_REVIEW -> target == COMPLETED || target == REJECTED;
      case PENDING_VERIFICATION, COMPLETED, REJECTED -> false;
    };
  }

  public boolean isTerminalResolution() {
    return this == COMPLETED || this == REJECTED;
  }
}
