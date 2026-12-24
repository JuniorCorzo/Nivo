package dev.angelcorzo.nivo.infrastructure.adapter.jpa.privacy;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link DataDeletionRequestData}.
 */
public interface DataDeletionRequestJpaRepository extends JpaRepository<DataDeletionRequestData, UUID> {
  Optional<DataDeletionRequestData> findByTrackingCodeAndRequesterEmailIgnoreCase(
    String trackingCode, String requesterEmail);

  Optional<DataDeletionRequestData> findByVerificationTokenHash(String verificationTokenHash);

  List<DataDeletionRequestData> findByStatusOrderByCreatedAtDesc(DataDeletionRequestStatus status);

  List<DataDeletionRequestData> findAllByOrderByCreatedAtDesc();

  boolean existsByTrackingCode(String trackingCode);
}
