package dev.angelcorzo.nivo.domain.usecase.privacy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequest;
import dev.angelcorzo.nivo.domain.model.privacy.DataDeletionRequestStatus;
import dev.angelcorzo.nivo.domain.model.privacy.SubmitDataDeletionResult;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.DataDeletionRequestNotFoundException;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.InvalidDeletionRequestException;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.InvalidDeletionStatusTransitionException;
import dev.angelcorzo.nivo.domain.model.privacy.exceptions.InvalidVerificationTokenException;
import dev.angelcorzo.nivo.domain.model.privacy.gateway.DataDeletionRequestRepository;
import dev.angelcorzo.nivo.domain.model.privacy.util.DeletionTokenHasher;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("DataDeletionRequest Use Cases Unit Tests")
class DataDeletionRequestUseCasesTest {

  @Mock
  private DataDeletionRequestRepository repository;

  @Mock
  private AuthenticationContextGateway authenticationContextGateway;

  @Test
  @DisplayName("SubmitDataDeletionRequestUseCase creates request with ARCO tracking code, SHA-256 hash, and 24h expiry")
  void shouldSubmitRequestWithHashedTokenAndExpiry() {
    final SubmitDataDeletionRequestUseCase useCase = new SubmitDataDeletionRequestUseCase(repository);
    when(repository.existsByTrackingCode(any())).thenReturn(false);
    when(repository.save(any(DataDeletionRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

    final SubmitDataDeletionResult result = useCase.execute(
      "  User@Example.COM ", "Ana Perez", "ABC123", "Eliminar mis datos personales");

    final DataDeletionRequest saved = result.request();
    final String rawToken = result.rawVerificationToken();

    assertNotNull(saved.getId());
    assertTrue(saved.getTrackingCode().startsWith("ARCO-"));
    assertEquals("user@example.com", saved.getRequesterEmail());
    assertEquals("Ana Perez", saved.getFullName());
    assertEquals("ABC123", saved.getLicensePlate());
    assertEquals("Eliminar mis datos personales", saved.getReason());
    assertEquals(DataDeletionRequestStatus.PENDING_VERIFICATION, saved.getStatus());
    assertNotNull(rawToken);
    assertEquals(64, saved.getVerificationTokenHash().length());
    assertEquals(DeletionTokenHasher.sha256Hex(rawToken), saved.getVerificationTokenHash());
    assertNotNull(saved.getVerificationExpiresAt());
    assertTrue(saved.getVerificationExpiresAt().isAfter(OffsetDateTime.now().plusHours(23)));
    assertNotNull(saved.getCreatedAt());
    assertNotNull(saved.getUpdatedAt());

    final ArgumentCaptor<DataDeletionRequest> captor = ArgumentCaptor.forClass(DataDeletionRequest.class);
    verify(repository).save(captor.capture());
    assertEquals(saved.getVerificationTokenHash(), captor.getValue().getVerificationTokenHash());
  }

  @Test
  @DisplayName("SubmitDataDeletionRequestUseCase rejects blank email")
  void shouldRejectBlankEmail() {
    final SubmitDataDeletionRequestUseCase useCase = new SubmitDataDeletionRequestUseCase(repository);

    assertThrows(InvalidDeletionRequestException.class,
      () -> useCase.execute("   ", "Ana", null, "reason"));
  }

  @Test
  @DisplayName("VerifyDataDeletionRequestUseCase verifies valid non-expired token and clears token hash")
  void shouldVerifyValidToken() {
    final VerifyDataDeletionRequestUseCase useCase = new VerifyDataDeletionRequestUseCase(repository);
    final String rawToken = "valid-raw-token";
    final String hash = DeletionTokenHasher.sha256Hex(rawToken);
    final OffsetDateTime now = OffsetDateTime.now();

    final DataDeletionRequest pending = DataDeletionRequest.builder()
      .id(UUID.randomUUID())
      .trackingCode("ARCO-12345678")
      .requesterEmail("user@example.com")
      .status(DataDeletionRequestStatus.PENDING_VERIFICATION)
      .verificationTokenHash(hash)
      .verificationExpiresAt(now.plusHours(12))
      .createdAt(now.minusHours(1))
      .updatedAt(now.minusHours(1))
      .build();

    when(repository.findByVerificationTokenHash(hash)).thenReturn(Optional.of(pending));
    when(repository.save(any(DataDeletionRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

    final DataDeletionRequest verified = useCase.execute(rawToken);

    assertEquals(DataDeletionRequestStatus.VERIFIED, verified.getStatus());
    assertNotNull(verified.getVerifiedAt());
    assertNull(verified.getVerificationTokenHash());
    assertNull(verified.getVerificationExpiresAt());
  }

  @Test
  @DisplayName("VerifyDataDeletionRequestUseCase rejects expired token")
  void shouldRejectExpiredToken() {
    final VerifyDataDeletionRequestUseCase useCase = new VerifyDataDeletionRequestUseCase(repository);
    final String rawToken = "expired-token";
    final String hash = DeletionTokenHasher.sha256Hex(rawToken);
    final OffsetDateTime now = OffsetDateTime.now();

    final DataDeletionRequest expired = DataDeletionRequest.builder()
      .id(UUID.randomUUID())
      .trackingCode("ARCO-87654321")
      .requesterEmail("user@example.com")
      .status(DataDeletionRequestStatus.PENDING_VERIFICATION)
      .verificationTokenHash(hash)
      .verificationExpiresAt(now.minusMinutes(1))
      .createdAt(now.minusHours(25))
      .updatedAt(now.minusHours(25))
      .build();

    when(repository.findByVerificationTokenHash(hash)).thenReturn(Optional.of(expired));

    assertThrows(InvalidVerificationTokenException.class, () -> useCase.execute(rawToken));
  }

  @Test
  @DisplayName("VerifyDataDeletionRequestUseCase rejects blank token")
  void shouldRejectBlankToken() {
    final VerifyDataDeletionRequestUseCase useCase = new VerifyDataDeletionRequestUseCase(repository);

    assertThrows(InvalidVerificationTokenException.class, () -> useCase.execute("  "));
  }

  @Test
  @DisplayName("GetDataDeletionRequestStatusUseCase matches tracking code and email case-insensitively")
  void shouldGetStatusByTrackingCodeAndEmail() {
    final GetDataDeletionRequestStatusUseCase useCase = new GetDataDeletionRequestStatusUseCase(repository);
    final DataDeletionRequest request = DataDeletionRequest.builder()
      .id(UUID.randomUUID())
      .trackingCode("ARCO-AABBCCDD")
      .requesterEmail("user@example.com")
      .status(DataDeletionRequestStatus.VERIFIED)
      .build();

    when(repository.findByTrackingCodeAndEmailIgnoreCase("ARCO-AABBCCDD", "user@example.com"))
      .thenReturn(Optional.of(request));

    final DataDeletionRequest found = useCase.execute(" arco-aabbccdd ", " USER@example.com ");
    assertEquals(request, found);
  }

  @Test
  @DisplayName("GetDataDeletionRequestStatusUseCase throws not found when tracking code and email do not match")
  void shouldThrowNotFoundWhenStatusLookupFails() {
    final GetDataDeletionRequestStatusUseCase useCase = new GetDataDeletionRequestStatusUseCase(repository);
    when(repository.findByTrackingCodeAndEmailIgnoreCase("ARCO-00000000", "other@example.com"))
      .thenReturn(Optional.empty());

    assertThrows(DataDeletionRequestNotFoundException.class,
      () -> useCase.execute("ARCO-00000000", "other@example.com"));
  }

  @Test
  @DisplayName("ListDataDeletionRequestsUseCase lists all or filters by status")
  void shouldListRequestsOptionallyByStatus() {
    final ListDataDeletionRequestsUseCase useCase = new ListDataDeletionRequestsUseCase(repository);
    final DataDeletionRequest req = DataDeletionRequest.builder()
      .id(UUID.randomUUID())
      .trackingCode("ARCO-11112222")
      .status(DataDeletionRequestStatus.IN_REVIEW)
      .build();

    when(repository.findAll()).thenReturn(List.of(req));
    when(repository.findByStatus(DataDeletionRequestStatus.IN_REVIEW)).thenReturn(List.of(req));

    assertEquals(1, useCase.execute(null).size());
    assertEquals(1, useCase.execute(DataDeletionRequestStatus.IN_REVIEW).size());
    verify(repository).findAll();
    verify(repository).findByStatus(DataDeletionRequestStatus.IN_REVIEW);
  }

  @Test
  @DisplayName("UpdateDataDeletionRequestStatusUseCase allows valid transition and records resolver metadata")
  void shouldTransitionVerifiedToCompletedWithResolverMetadata() {
    final UpdateDataDeletionRequestStatusUseCase useCase = new UpdateDataDeletionRequestStatusUseCase(repository,
      authenticationContextGateway);
    final UUID requestId = UUID.randomUUID();
    final UUID adminId = UUID.randomUUID();
    final DataDeletionRequest verified = DataDeletionRequest.builder()
      .id(requestId)
      .trackingCode("ARCO-33334444")
      .requesterEmail("user@example.com")
      .status(DataDeletionRequestStatus.VERIFIED)
      .createdAt(OffsetDateTime.now().minusDays(1))
      .updatedAt(OffsetDateTime.now().minusHours(2))
      .build();

    when(repository.findById(requestId)).thenReturn(Optional.of(verified));
    when(authenticationContextGateway.getCurrentUserId()).thenReturn(adminId);
    when(repository.save(any(DataDeletionRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

    final DataDeletionRequest updated = useCase.execute(
      requestId, DataDeletionRequestStatus.COMPLETED, "Datos anonimizados correctamente");

    assertEquals(DataDeletionRequestStatus.COMPLETED, updated.getStatus());
    assertEquals(adminId, updated.getResolvedBy());
    assertNotNull(updated.getResolvedAt());
    assertEquals("Datos anonimizados correctamente", updated.getResolutionNote());
  }

  @Test
  @DisplayName("UpdateDataDeletionRequestStatusUseCase rejects invalid transition from PENDING_VERIFICATION")
  void shouldRejectInvalidStatusTransition() {
    final UpdateDataDeletionRequestStatusUseCase useCase = new UpdateDataDeletionRequestStatusUseCase(repository,
      authenticationContextGateway);
    final UUID requestId = UUID.randomUUID();
    final DataDeletionRequest pending = DataDeletionRequest.builder()
      .id(requestId)
      .trackingCode("ARCO-55556666")
      .status(DataDeletionRequestStatus.PENDING_VERIFICATION)
      .build();

    when(repository.findById(requestId)).thenReturn(Optional.of(pending));

    assertThrows(InvalidDeletionStatusTransitionException.class,
      () -> useCase.execute(requestId, DataDeletionRequestStatus.COMPLETED, "Intento invalido"));
  }

  @Test
  @DisplayName("UpdateDataDeletionRequestStatusUseCase rejects transition out of terminal state COMPLETED")
  void shouldRejectTransitionFromCompleted() {
    final UpdateDataDeletionRequestStatusUseCase useCase = new UpdateDataDeletionRequestStatusUseCase(repository,
      authenticationContextGateway);
    final UUID requestId = UUID.randomUUID();
    final DataDeletionRequest completed = DataDeletionRequest.builder()
      .id(requestId)
      .trackingCode("ARCO-77778888")
      .status(DataDeletionRequestStatus.COMPLETED)
      .build();

    when(repository.findById(requestId)).thenReturn(Optional.of(completed));

    assertThrows(InvalidDeletionStatusTransitionException.class,
      () -> useCase.execute(requestId, DataDeletionRequestStatus.IN_REVIEW, "Reabrir"));
  }
}
