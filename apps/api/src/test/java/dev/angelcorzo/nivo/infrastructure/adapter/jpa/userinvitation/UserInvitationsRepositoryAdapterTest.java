package dev.angelcorzo.nivo.infrastructure.adapter.jpa.userinvitation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import dev.angelcorzo.nivo.domain.model.userinvitations.UserInvitationStatus;
import dev.angelcorzo.nivo.domain.model.userinvitations.UserInvitations;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.userinvitation.mapper.UserInvitationsMapper;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("UserInvitationsRepositoryAdapter Unit Tests")
class UserInvitationsRepositoryAdapterTest {

  private UserInvitationsRepositoryData repository;
  private UserInvitationsMapper mapper;
  private UserInvitationsRepositoryAdapter adapter;

  @BeforeEach
  void setUp() {
    repository = mock(UserInvitationsRepositoryData.class);
    mapper = mock(UserInvitationsMapper.class);
    adapter = new UserInvitationsRepositoryAdapter(repository, mapper);
  }

  @Test
  @DisplayName("Should find all invitations by tenant ID")
  void shouldFindAllByTenantId() {
    UUID tenantId = UUID.randomUUID();
    UserInvitationsData data = new UserInvitationsData();
    UserInvitations entity = UserInvitations.builder().id(UUID.randomUUID()).build();

    when(repository.findAllByTenantId(tenantId)).thenReturn(List.of(data));
    when(mapper.toEntity(data)).thenReturn(entity);

    List<UserInvitations> result = adapter.findAllInvitationsByTenantId(tenantId);

    assertThat(result).hasSize(1);
    assertThat(result.get(0)).isEqualTo(entity);
  }

  @Test
  @DisplayName("Should find invitation by token")
  void shouldFindByToken() {
    UUID token = UUID.randomUUID();
    UserInvitationsData data = new UserInvitationsData();
    UserInvitations entity = UserInvitations.builder().id(UUID.randomUUID()).token(token).build();

    when(repository.findByToken(token)).thenReturn(Optional.of(data));
    when(mapper.toEntity(data)).thenReturn(entity);

    Optional<UserInvitations> result = adapter.findByToken(token);

    assertThat(result).isPresent();
    assertThat(result.get().getToken()).isEqualTo(token);
  }

  @Test
  @DisplayName("Should accept invitation")
  void shouldAcceptInvitation() {
    UUID id = UUID.randomUUID();
    UserInvitationsData data = new UserInvitationsData();
    UserInvitations entity = UserInvitations.builder().id(id).status(UserInvitationStatus.ACCEPTED).build();

    when(repository.findById(id)).thenReturn(Optional.of(data));
    when(mapper.toEntity(data)).thenReturn(entity);

    UserInvitations result = adapter.acceptedInvitation(id);

    assertThat(result).isNotNull();
    assertThat(result.getStatus()).isEqualTo(UserInvitationStatus.ACCEPTED);
    verify(repository).acceptedInvitation(id);
  }

  @Test
  @DisplayName("Should revoke invitation")
  void shouldRevokeInvitation() {
    UUID id = UUID.randomUUID();
    when(repository.revokeInvitation(id)).thenReturn(1);

    Boolean result = adapter.revokeInvitation(id);

    assertThat(result).isTrue();
    verify(repository).revokeInvitation(id);
  }

  @Test
  @DisplayName("Should save and reload invitation")
  void shouldSaveInvitation() {
    UUID id = UUID.randomUUID();
    UserInvitations entity = UserInvitations.builder().id(id).build();
    UserInvitationsData data = new UserInvitationsData();

    when(mapper.toData(any())).thenReturn(data);
    when(repository.saveAndFlush(any())).thenReturn(data);
    when(mapper.toEntity(any())).thenReturn(entity);
    when(repository.findById(any())).thenReturn(Optional.of(data));

    UserInvitations result = adapter.save(entity);

    assertThat(result).isNotNull().isEqualTo(entity);
    verify(repository).saveAndFlush(any());
  }

  @Test
  @DisplayName("Should delegate purge of expired and revoked invitations before cutoff")
  void shouldPurgeExpiredAndRevokedBeforeCutoff() {
    final OffsetDateTime cutoff = OffsetDateTime.of(2026, 9, 25, 3, 0, 0, 0, ZoneOffset.UTC);
    when(this.repository.purgeExpiredAndRevokedBefore(cutoff)).thenReturn(4);

    final int deleted = this.adapter.purgeExpiredAndRevokedBefore(cutoff);

    assertThat(deleted).isEqualTo(4);
    verify(this.repository).purgeExpiredAndRevokedBefore(cutoff);
  }
}
