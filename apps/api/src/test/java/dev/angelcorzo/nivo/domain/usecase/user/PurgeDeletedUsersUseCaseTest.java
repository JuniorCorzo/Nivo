package dev.angelcorzo.nivo.domain.usecase.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.model.users.gateways.UsersRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("PurgeDeletedUsersUseCase Tests")
class PurgeDeletedUsersUseCaseTest {

  private static final Instant FIXED_INSTANT = Instant.parse("2026-12-24T03:00:00Z");

  @Mock
  private UsersRepository usersRepository;

  private PurgeDeletedUsersUseCase useCase;

  @BeforeEach
  void setUp() {
    final Clock fixedClock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
    useCase = new PurgeDeletedUsersUseCase(usersRepository, fixedClock);
  }

  @Test
  @DisplayName("Should compute cutoff from clock minus grace days and return anonymized row count")
  void shouldComputeCutoffAndReturnAnonymizedCount() {
    final OffsetDateTime expectedNow = OffsetDateTime.ofInstant(FIXED_INSTANT, ZoneOffset.UTC);
    final OffsetDateTime expectedCutoff = expectedNow.minusDays(30);
    when(usersRepository.anonymizeDeletedUsersBefore(expectedCutoff, expectedNow)).thenReturn(4);

    final int anonymized = useCase.execute(30);

    assertThat(anonymized).isEqualTo(4);
    verify(usersRepository).anonymizeDeletedUsersBefore(expectedCutoff, expectedNow);
  }

  @Test
  @DisplayName("Should return zero when no soft-deleted users qualify for anonymization")
  void shouldReturnZeroWhenNoUsersQualify() {
    final OffsetDateTime expectedNow = OffsetDateTime.ofInstant(FIXED_INSTANT, ZoneOffset.UTC);
    final OffsetDateTime expectedCutoff = expectedNow.minusDays(15);
    when(usersRepository.anonymizeDeletedUsersBefore(expectedCutoff, expectedNow)).thenReturn(0);

    final int anonymized = useCase.execute(15);

    assertThat(anonymized).isZero();
    verify(usersRepository).anonymizeDeletedUsersBefore(expectedCutoff, expectedNow);
  }

  @Test
  @DisplayName("Should allow zero grace days and pass current timestamp as cutoff")
  void shouldAllowZeroGraceDays() {
    final OffsetDateTime expectedNow = OffsetDateTime.ofInstant(FIXED_INSTANT, ZoneOffset.UTC);
    when(usersRepository.anonymizeDeletedUsersBefore(expectedNow, expectedNow)).thenReturn(2);

    final int anonymized = useCase.execute(0);

    assertThat(anonymized).isEqualTo(2);
    verify(usersRepository).anonymizeDeletedUsersBefore(expectedNow, expectedNow);
  }

  @Test
  @DisplayName("Should reject negative grace days without querying repository")
  void shouldRejectNegativeGraceDays() {
    assertThatThrownBy(() -> useCase.execute(-1))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessage("graceDays must not be negative");

    verifyNoInteractions(usersRepository);
  }
}
