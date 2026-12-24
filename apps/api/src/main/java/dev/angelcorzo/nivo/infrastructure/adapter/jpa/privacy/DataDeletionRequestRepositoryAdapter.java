package dev.angelcorzo.nivo.infrastructure.adapter.jpa.privacy;

import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import dev.angelcorzo.nivo.domain.model.privacy.gateway.DataDeletionRequestRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * JPA-backed implementation of {@link DataDeletionRequestRepository}.
 */
@Repository
@RequiredArgsConstructor
public class DataDeletionRequestRepositoryAdapter implements DataDeletionRequestRepository {
  private final DataDeletionRequestJpaRepository jpaRepository;
  private final DataDeletionRequestJpaMapper mapper;

  @Override
  public DataDeletionRequest save(final DataDeletionRequest request) {
    final DataDeletionRequestData saved = this.jpaRepository.save(this.mapper.toEntity(request));
    return this.mapper.toDomain(saved);
  }

  @Override
  public Optional<DataDeletionRequest> findById(final UUID id) {
    return this.jpaRepository.findById(id).map(this.mapper::toDomain);
  }

  @Override
  public Optional<DataDeletionRequest> findByTrackingCodeAndEmailIgnoreCase(final String trackingCode,
    final String email) {
    return this.jpaRepository.findByTrackingCodeAndRequesterEmailIgnoreCase(trackingCode, email)
      .map(this.mapper::toDomain);
  }

  @Override
  public Optional<DataDeletionRequest> findByVerificationTokenHash(final String tokenHash) {
    return this.jpaRepository.findByVerificationTokenHash(tokenHash).map(this.mapper::toDomain);
  }

  @Override
  public List<DataDeletionRequest> findAll() {
    return this.jpaRepository.findAllByOrderByCreatedAtDesc()
      .stream()
      .map(this.mapper::toDomain)
      .toList();
  }

  @Override
  public List<DataDeletionRequest> findByStatus(final DataDeletionRequestStatus status) {
    return this.jpaRepository.findByStatusOrderByCreatedAtDesc(status)
      .stream()
      .map(this.mapper::toDomain)
      .toList();
  }

  @Override
  public boolean existsByTrackingCode(final String trackingCode) {
    return this.jpaRepository.existsByTrackingCode(trackingCode);
  }
}
