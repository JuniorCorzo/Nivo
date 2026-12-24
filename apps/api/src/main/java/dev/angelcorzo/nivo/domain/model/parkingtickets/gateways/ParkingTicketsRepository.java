package dev.angelcorzo.nivo.domain.model.parkingtickets.gateways;

import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.enums.ParkingTicketStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ParkingTicketsRepository {
  Optional<ParkingTickets> findById(UUID id);

  Optional<ParkingTickets> findByTenantIdAndId(UUID tenantId, UUID id);

  boolean existsById(UUID id);

  ParkingTickets getReferenceById(UUID id);

  ParkingTickets save(ParkingTickets parkingTickets);

  ParkingTickets prepareCheckout(UUID ticketId, BigDecimal amountToCharge);

  ParkingTickets changeStatus(UUID ticketId, ParkingTicketStatus status);

  ParkingTickets closeTicket(UUID ticketId);

  List<ParkingTickets> findAllByParkingLotId(UUID parkingLotId);

  Optional<ParkingTickets> findActiveBySlotId(UUID slotId);

  List<ParkingTickets> findTicketsWithExpiredPhotos(OffsetDateTime cutoff);

  List<ParkingTickets> findTicketsWithExpiredPii(OffsetDateTime cutoff);
}
