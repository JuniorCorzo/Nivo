package dev.angelcorzo.nivo.domain.usecase.ticket;

import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.enums.ParkingTicketStatus;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.VehiclePhotoStorageGateway;
import dev.angelcorzo.nivo.domain.model.parkingtickets.valueobjects.TicketRetentionResult;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Enforces retention and anonymization policies on closed and lost parking tickets.
 *
 * <p>
 * Open tickets are never modified. Analytical and financial fields ({@code entryTime}, {@code exitTime},
 * {@code status}, {@code totalToCharge}, {@code tenant}, {@code slot}, {@code rate}) are preserved intact so daily
 * summaries and dashboard aggregates remain accurate.
 */
@RequiredArgsConstructor
public class EnforceTicketRetentionUseCase {

  private static final String ANONYMIZED_PLATE_PREFIX = "ANON-";
  private static final int ANONYMIZED_HASH_LENGTH = 12;

  private final ParkingTicketsRepository parkingTicketsRepository;
  private final VehiclePhotoStorageGateway photoStorageGateway;
  private final Clock clock;

  /**
   * Executes both photo reference cleanup and PII anonymization using the provided retention windows.
   *
   * @param photoRetentionDays
   *          minimum age in days before vehicle photo references are removed
   * @param piiRetentionDays
   *          minimum age in days before license plates and phone numbers are anonymized
   * @return counts of cleared photos and anonymized tickets
   */
  public TicketRetentionResult execute(final int photoRetentionDays, final int piiRetentionDays) {
    final OffsetDateTime now = OffsetDateTime.now(this.clock);
    final OffsetDateTime photoCutoff = now.minusDays(photoRetentionDays);
    final OffsetDateTime piiCutoff = now.minusDays(piiRetentionDays);

    final int clearedPhotos = purgeExpiredPhotos(photoCutoff);
    final int anonymizedTickets = anonymizeExpiredPii(piiCutoff, now);

    return new TicketRetentionResult(clearedPhotos, anonymizedTickets);
  }

  /**
   * Generates a deterministic anonymized license plate marker fitting within {@code VARCHAR(20)}.
   *
   * @param ticketId
   *          unique identifier of the parking ticket
   * @return deterministic marker in the format {@code ANON-<12 uppercase hex chars>}
   */
  public static String anonymizeLicensePlate(final UUID ticketId) {
    if (ticketId == null) {
      return ANONYMIZED_PLATE_PREFIX + "UNKNOWN";
    }
    try {
      final MessageDigest digest = MessageDigest.getInstance("SHA-256");
      final byte[] hashBytes = digest.digest(ticketId.toString().getBytes(StandardCharsets.UTF_8));
      final String hex = HexFormat.of().withUpperCase().formatHex(hashBytes);
      return ANONYMIZED_PLATE_PREFIX + hex.substring(0, ANONYMIZED_HASH_LENGTH);
    } catch (final NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 algorithm is required for ticket anonymization", e);
    }
  }

  private int purgeExpiredPhotos(final OffsetDateTime photoCutoff) {
    final long count = this.parkingTicketsRepository.findTicketsWithExpiredPhotos(photoCutoff)
      .stream()
      .filter(this::isRetentionEligible)
      .filter(this::hasPhotoUrl)
      .peek(this::clearTicketPhoto)
      .count();
    return Math.toIntExact(count);
  }

  private int anonymizeExpiredPii(final OffsetDateTime piiCutoff, final OffsetDateTime anonymizedAt) {
    final long count = this.parkingTicketsRepository.findTicketsWithExpiredPii(piiCutoff)
      .stream()
      .filter(this::isRetentionEligible)
      .filter(ticket -> ticket.getAnonymizedAt() == null)
      .peek(ticket -> anonymizeTicketPii(ticket, anonymizedAt))
      .count();
    return Math.toIntExact(count);
  }

  private boolean isRetentionEligible(final ParkingTickets ticket) {
    if (ticket == null || ticket.getStatus() == null) {
      return false;
    }
    return ticket.getStatus() == ParkingTicketStatus.CLOSED || ticket.getStatus() == ParkingTicketStatus.LOST;
  }

  private boolean hasPhotoUrl(final ParkingTickets ticket) {
    return ticket.getPhotoUrl() != null && !ticket.getPhotoUrl().isBlank();
  }

  private void clearTicketPhoto(final ParkingTickets ticket) {
    final String photoUrl = ticket.getPhotoUrl();
    this.photoStorageGateway.deleteByUrl(photoUrl);

    final ParkingTickets updatedTicket = ticket.toBuilder()
      .photoUrl(null)
      .build();
    this.parkingTicketsRepository.save(updatedTicket);
  }

  private void anonymizeTicketPii(final ParkingTickets ticket, final OffsetDateTime anonymizedAt) {
    final ParkingTickets anonymizedTicket = ticket.toBuilder()
      .licensePlate(anonymizeLicensePlate(ticket.getId()))
      .phoneNumber(null)
      .anonymizedAt(anonymizedAt)
      .build();
    this.parkingTicketsRepository.save(anonymizedTicket);
  }
}
