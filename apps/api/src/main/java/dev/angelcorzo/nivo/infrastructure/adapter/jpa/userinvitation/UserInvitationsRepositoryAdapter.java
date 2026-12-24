package dev.angelcorzo.nivo.infrastructure.adapter.jpa.userinvitation;

import dev.angelcorzo.nivo.domain.model.userinvitations.UserInvitations;
import dev.angelcorzo.nivo.domain.model.userinvitations.gateways.UserInvitationsRepository;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.helper.AdapterOperations;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.userinvitation.mapper.UserInvitationsMapper;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class UserInvitationsRepositoryAdapter
  extends
    AdapterOperations<UserInvitations, UserInvitationsData, UUID, UserInvitationsRepositoryData>
  implements
    UserInvitationsRepository {

  protected UserInvitationsRepositoryAdapter(UserInvitationsRepositoryData repository, UserInvitationsMapper mapper) {
    super(repository, mapper);
  }

  @Override
  public List<UserInvitations> findAllInvitationsByTenantId(UUID tenantId) {
    return this.repository.findAllByTenantId(tenantId).stream().map(super::toEntity).toList();
  }

  @Override
  public Optional<UserInvitations> findByToken(UUID token) {
    return this.repository.findByToken(token).map(super::toEntity);
  }

  @Override
  public UserInvitations save(UserInvitations entity) {
    final UserInvitations userInvitationCreated = super.save(entity);

    return Optional.ofNullable(userInvitationCreated)
      .map(UserInvitations::getId)
      .flatMap(this::findById)
      .orElse(userInvitationCreated);
  }

  @Override
  public UserInvitations acceptedInvitation(UUID id) {
    this.repository.acceptedInvitation(id);

    return this.findById(id).orElseThrow();
  }

  @Override
  public Boolean revokeInvitation(UUID id) {
    return this.repository.revokeInvitation(id) == 1;
  }

  /**
   * Permanently purges {@code EXPIRED} and {@code REVOKED} invitations older than {@code cutoff}.
   *
   * @param cutoff
   *          exclusive upper bound evaluated against expiration/update/creation timestamp
   * @return number of purged invitation rows
   */
  @Override
  public int purgeExpiredAndRevokedBefore(final OffsetDateTime cutoff) {
    return this.repository.purgeExpiredAndRevokedBefore(cutoff);
  }
}
