package dev.angelcorzo.nivo.domain.usecase.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.enums.ParkingTicketStatus;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.VehiclePhotoStorageGateway;
import dev.angelcorzo.nivo.domain.model.parkingtickets.valueobjects.TicketRetentionResult;
import dev.angelcorzo.nivo.domain.model.rates.valueobject.RateReference;
import dev.angelcorzo.nivo.domain.model.slots.valueobject.SlotsReference;
import dev.angelcorzo.nivo.domain.model.tenants.valueobject.TenantReference;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@DisplayName("EnforceTicketRetentionUseCase Unit Tests")
class EnforceTicketRetentionUseCaseTest {

  private static final int PHOTO_RETENTION_DAYS = 90;
  private static final int PII_RETENTION_DAYS = 730;
  private static final Instant FIXED_NOW = Instant.parse("2026-12-24T03:00:00Z");
  private static final OffsetDateTime EXPECTED_NOW = OffsetDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC);

  private ParkingTicketsRepository parkingTicketsRepository;
  private VehiclePhotoStorageGateway photoStorageGateway;
  private EnforceTicketRetentionUseCase useCase;

  @BeforeEach
  void setUp() {
    this.parkingTicketsRepository = mock(ParkingTicketsRepository.class);
    this.photoStorageGateway = mock(VehiclePhotoStorageGateway.class);
    final Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
    this.useCase = new EnforceTicketRetentionUseCase(
      this.parkingTicketsRepository, this.photoStorageGateway, fixedClock);
  }

  @Test
  @DisplayName("Should return zero counts when no tickets exceed retention thresholds")
  void shouldReturnZeroCountsWhenNoExpiredTickets() {
    final OffsetDateTime expectedPhotoCutoff = EXPECTED_NOW.minusDays(PHOTO_RETENTION_DAYS);
    final OffsetDateTime expectedPiiCutoff = EXPECTED_NOW.minusDays(PII_RETENTION_DAYS);

    when(this.parkingTicketsRepository.findTicketsWithExpiredPhotos(expectedPhotoCutoff)).thenReturn(List.of());
    when(this.parkingTicketsRepository.findTicketsWithExpiredPii(expectedPiiCutoff)).thenReturn(List.of());

    final TicketRetentionResult result = this.useCase.execute(PHOTO_RETENTION_DAYS, PII_RETENTION_DAYS);

    assertThat(result).isEqualTo(new TicketRetentionResult(0, 0));
    verifyNoInteractions(this.photoStorageGateway);
    verify(this.parkingTicketsRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should never touch OPEN tickets even if returned by repository")
  void shouldNeverTouchOpenTickets() {
    final ParkingTickets openTicket = buildTicket(
      UUID.randomUUID(),
      ParkingTicketStatus.OPEN,
      EXPECTED_NOW.minusDays(800),
      "ABC123",
      "+573001234567",
      "https://storage.example.com/open.jpg");

    when(this.parkingTicketsRepository.findTicketsWithExpiredPhotos(any())).thenReturn(List.of(openTicket));
    when(this.parkingTicketsRepository.findTicketsWithExpiredPii(any())).thenReturn(List.of(openTicket));

    final TicketRetentionResult result = this.useCase.execute(PHOTO_RETENTION_DAYS, PII_RETENTION_DAYS);

    assertThat(result).isEqualTo(new TicketRetentionResult(0, 0));
    verifyNoInteractions(this.photoStorageGateway);
    verify(this.parkingTicketsRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should clear photo URL and invoke storage port for CLOSED and LOST tickets older than 90 days")
  void shouldClearPhotosForExpiredClosedAndLostTickets() {
    final ParkingTickets closedTicket = buildTicket(
      UUID.randomUUID(),
      ParkingTicketStatus.CLOSED,
      EXPECTED_NOW.minusDays(120),
      "XYZ789",
      "+573009876543",
      "https://storage.example.com/closed.jpg");
    final ParkingTickets lostTicket = buildTicket(
      UUID.randomUUID(),
      ParkingTicketStatus.LOST,
      EXPECTED_NOW.minusDays(95),
      "DEF456",
      "+573005551111",
      "https://storage.example.com/lost.jpg");

    when(this.parkingTicketsRepository.findTicketsWithExpiredPhotos(any()))
      .thenReturn(List.of(closedTicket, lostTicket));
    when(this.parkingTicketsRepository.findTicketsWithExpiredPii(any())).thenReturn(List.of());
    when(this.parkingTicketsRepository.save(any(ParkingTickets.class))).thenAnswer(inv -> inv.getArgument(0));

    final TicketRetentionResult result = this.useCase.execute(PHOTO_RETENTION_DAYS, PII_RETENTION_DAYS);

    assertThat(result).isEqualTo(new TicketRetentionResult(2, 0));
    verify(this.photoStorageGateway).deleteByUrl("https://storage.example.com/closed.jpg");
    verify(this.photoStorageGateway).deleteByUrl("https://storage.example.com/lost.jpg");

    final ArgumentCaptor<ParkingTickets> savedCaptor = ArgumentCaptor.forClass(ParkingTickets.class);
    verify(this.parkingTicketsRepository, org.mockito.Mockito.times(2)).save(savedCaptor.capture());

    for (final ParkingTickets saved : savedCaptor.getAllValues()) {
      assertThat(saved.getPhotoUrl()).isNull();
      assertThat(saved.getLicensePlate()).isNotBlank();
      assertThat(saved.getPhoneNumber()).isNotBlank();
      assertThat(saved.getAnonymizedAt()).isNull();
    }
  }

  @Test
  @DisplayName("Should skip blank photo URLs without invoking storage port")
  void shouldSkipBlankPhotoUrls() {
    final ParkingTickets ticketWithBlankPhoto = buildTicket(
      UUID.randomUUID(),
      ParkingTicketStatus.CLOSED,
      EXPECTED_NOW.minusDays(100),
      "BLK001",
      "+573000000000",
      "   ");

    when(this.parkingTicketsRepository.findTicketsWithExpiredPhotos(any()))
      .thenReturn(List.of(ticketWithBlankPhoto));
    when(this.parkingTicketsRepository.findTicketsWithExpiredPii(any())).thenReturn(List.of());

    final TicketRetentionResult result = this.useCase.execute(PHOTO_RETENTION_DAYS, PII_RETENTION_DAYS);

    assertThat(result).isEqualTo(new TicketRetentionResult(0, 0));
    verifyNoInteractions(this.photoStorageGateway);
    verify(this.parkingTicketsRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should anonymize plate and phone while preserving financial and analytical fields")
  void shouldAnonymizeExpiredTicketsAndPreserveAnalyticalFields() {
    final UUID ticketId = UUID.fromString("11111111-2222-3333-4444-555555555555");
    final OffsetDateTime entryTime = EXPECTED_NOW.minusDays(750);
    final OffsetDateTime exitTime = entryTime.plusHours(3);
    final BigDecimal totalToCharge = new BigDecimal("18500.00");
    final TenantReference tenant = TenantReference.builder().id(UUID.randomUUID()).build();
    final SlotsReference slot = SlotsReference.builder().id(UUID.randomUUID()).build();
    final RateReference rate = RateReference.builder().id(UUID.randomUUID()).build();

    final ParkingTickets expiredTicket = ParkingTickets.builder()
      .id(ticketId)
      .tenant(tenant)
      .slot(slot)
      .rate(rate)
      .licensePlate("QWE123")
      .phoneNumber("+573112223344")
      .entryTime(entryTime)
      .exitTime(exitTime)
      .closedAt(exitTime)
      .totalToCharge(totalToCharge)
      .status(ParkingTicketStatus.CLOSED)
      .build();

    when(this.parkingTicketsRepository.findTicketsWithExpiredPhotos(any())).thenReturn(List.of());
    when(this.parkingTicketsRepository.findTicketsWithExpiredPii(any())).thenReturn(List.of(expiredTicket));
    when(this.parkingTicketsRepository.save(any(ParkingTickets.class))).thenAnswer(inv -> inv.getArgument(0));

    final TicketRetentionResult result = this.useCase.execute(PHOTO_RETENTION_DAYS, PII_RETENTION_DAYS);

    assertThat(result).isEqualTo(new TicketRetentionResult(0, 1));
    final ArgumentCaptor<ParkingTickets> captor = ArgumentCaptor.forClass(ParkingTickets.class);
    verify(this.parkingTicketsRepository).save(captor.capture());

    final ParkingTickets saved = captor.getValue();
    assertThat(saved.getLicensePlate())
      .startsWith("ANON-")
      .hasSizeLessThanOrEqualTo(20)
      .isNotEqualTo("QWE123");
    assertThat(saved.getPhoneNumber()).isNull();
    assertThat(saved.getAnonymizedAt()).isEqualTo(EXPECTED_NOW);

    assertThat(saved.getEntryTime()).isEqualTo(entryTime);
    assertThat(saved.getExitTime()).isEqualTo(exitTime);
    assertThat(saved.getStatus()).isEqualTo(ParkingTicketStatus.CLOSED);
    assertThat(saved.getTotalToCharge()).isEqualByComparingTo(totalToCharge);
    assertThat(saved.getTenant()).isEqualTo(tenant);
    assertThat(saved.getSlot()).isEqualTo(slot);
    assertThat(saved.getRate()).isEqualTo(rate);
  }

  @Test
  @DisplayName("Should produce deterministic anonymized plate per ticket ID and skip already anonymized tickets")
  void shouldProduceDeterministicPlateAndSkipAlreadyAnonymized() {
    final UUID ticketId = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
    final ParkingTickets alreadyAnonymized = buildTicket(
      UUID.randomUUID(),
      ParkingTicketStatus.CLOSED,
      EXPECTED_NOW.minusDays(900),
      "ANON-000000000000",
      null,
      null);
    alreadyAnonymized.setAnonymizedAt(EXPECTED_NOW.minusDays(10));

    final String firstMarker = EnforceTicketRetentionUseCase.anonymizeLicensePlate(ticketId);
    final String secondMarker = EnforceTicketRetentionUseCase.anonymizeLicensePlate(ticketId);
    final String differentMarker = EnforceTicketRetentionUseCase.anonymizeLicensePlate(UUID.randomUUID());

    assertThat(firstMarker).isEqualTo(secondMarker).startsWith("ANON-").hasSizeLessThanOrEqualTo(20);
    assertThat(differentMarker).isNotEqualTo(firstMarker);

    when(this.parkingTicketsRepository.findTicketsWithExpiredPhotos(any())).thenReturn(List.of());
    when(this.parkingTicketsRepository.findTicketsWithExpiredPii(any())).thenReturn(List.of(alreadyAnonymized));

    final TicketRetentionResult result = this.useCase.execute(PHOTO_RETENTION_DAYS, PII_RETENTION_DAYS);
    assertThat(result).isEqualTo(new TicketRetentionResult(0, 0));
    verify(this.parkingTicketsRepository, never()).save(any());
  }

  private ParkingTickets buildTicket(
    final UUID id,
    final ParkingTicketStatus status,
    final OffsetDateTime entryTime,
    final String licensePlate,
    final String phoneNumber,
    final String photoUrl) {
    return ParkingTickets.builder()
      .id(id)
      .tenant(TenantReference.builder().id(UUID.randomUUID()).build())
      .slot(SlotsReference.builder().id(UUID.randomUUID()).build())
      .rate(RateReference.builder().id(UUID.randomUUID()).build())
      .status(status)
      .entryTime(entryTime)
      .exitTime(status == ParkingTicketStatus.OPEN ? null : entryTime.plusHours(2))
      .closedAt(status == ParkingTicketStatus.CLOSED ? entryTime.plusHours(2) : null)
      .totalToCharge(status == ParkingTicketStatus.OPEN ? null : new BigDecimal("10000.00"))
      .licensePlate(licensePlate)
      .phoneNumber(phoneNumber)
      .photoUrl(photoUrl)
      .build();
  }
}
