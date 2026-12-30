package dev.angelcorzo.nivo.domain.model.privacy;

/**
 * Result of submitting a new data deletion request, pairing the persisted entity with the ephemeral raw verification
 * token (which is never persisted).
 */
public record SubmitDataDeletionResult(DataDeletionRequest request, String rawVerificationToken) {
}
