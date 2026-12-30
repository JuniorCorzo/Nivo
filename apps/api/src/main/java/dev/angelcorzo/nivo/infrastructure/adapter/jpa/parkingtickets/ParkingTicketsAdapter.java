package dev.angelcorzo.nivo.infrastructure.adapter.jpa.parkingtickets;

import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTicketNotFound;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.enums.ParkingTicketStatus;
import dev.angelcorzo.nivo.domain.model.parkingtickets.events.TicketClosedEvent;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.slots.enums.SlotStatus;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.helper.AdapterOperations;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.parkingtickets.mappers.ParkingTicketMapper;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pure JPA repository adapter for {@link ParkingTickets}.
 */
@Repository("parkingTicketsAdapter")
public class ParkingTicketsAdapter
  extends
    AdapterOperations<ParkingTickets, ParkingTicketsData, UUID, ParkingTicketsRepositoryData>
  implements
    ParkingTicketsRepository {

  private static final List<ParkingTicketStatus> RETENTION_ELIGIBLE_STATUSES = List.of(
    ParkingTicketStatus.CLOSED, ParkingTicketStatus.LOST);

  private final ApplicationEventPublisher eventPublisher;

  public ParkingTicketsAdapter(
    final ParkingTicketsRepositoryData repository,
    final ParkingTicketMapper mapper,
    final ApplicationEventPublisher eventPublisher) {
    super(repository, mapper);
    this.eventPublisher = eventPublisher;
  }

  @Override
  public Optional<ParkingTickets> findByTenantIdAndId(final UUID tenantId, final UUID id) {
    return super.repository.findByTenant_IdAndId(tenantId, id).map(super::toEntity);
  }

  @Override
  public boolean existsById(final UUID id) {
    return super.repository.existsById(id);
  }

  @Override
  public ParkingTickets getReferenceById(final UUID id) {
    return super.mapper.toEntity(super.repository.getReferenceById(id));
  }

  @Override
  public ParkingTickets prepareCheckout(final UUID ticketId, final BigDecimal amountToCharge) {
    super.repository.prepareCheckout(ticketId, amountToCharge);
    return super.findById(ticketId).orElseThrow(() -> new ParkingTicketNotFound(ticketId));
  }

  @Override
  public ParkingTickets changeStatus(final UUID ticketId, final ParkingTicketStatus status) {
    super.repository.changeStatus(ticketId, status);
    return super.repository.findById(ticketId).map(super::toEntity).orElse(null);
  }

  @Transactional
  @Override
  public ParkingTickets closeTicket(final UUID ticketId) {
    final ParkingTicketsData ticket = super.repository.findById(ticketId).orElse(null);
    if (ticket == null) {
      return null;
    }

    ticket.setStatus(ParkingTicketStatus.CLOSED);
    ticket.setClosedAt(OffsetDateTime.now());

    if (ticket.getSlot() != null) {
      ticket.getSlot().setStatus(SlotStatus.AVAILABLE);
    }

    final ParkingTicketsData savedTicket = super.repository.save(ticket);
    publishTicketClosedEvent(savedTicket);
    return super.mapper.toEntity(savedTicket);
  }

  private void publishTicketClosedEvent(final ParkingTicketsData ticket) {
    if (this.eventPublisher == null || ticket == null || ticket.getTenant() == null || ticket.getSlot() == null
      || ticket.getSlot().getParking() == null) {
      return;
    }
    final UUID tenantId = ticket.getTenant().getId();
    final UUID parkingId = ticket.getSlot().getParking().getId();
    if (tenantId == null || parkingId == null) {
      return;
    }
    this.eventPublisher.publishEvent(new TicketClosedEvent(ticket.getId(), tenantId, parkingId));
  }

  @Override
  public List<ParkingTickets> findAllByParkingLotId(final UUID parkingLotId) {
    return super.repository.findAllBySlot_Parking_Id(parkingLotId)
      .stream()
      .map(super::toEntity)
      .toList();
  }

  @Override
  public Optional<ParkingTickets> findActiveBySlotId(final UUID slotId) {
    return super.repository.findActiveBySlotId(slotId).map(super::toEntity);
  }

  @Override
  public List<ParkingTickets> findTicketsWithExpiredPhotos(final OffsetDateTime cutoff) {
    return super.repository.findExpiredPhotoTickets(RETENTION_ELIGIBLE_STATUSES, cutoff)
      .stream()
      .map(super::toEntity)
      .toList();
  }

  @Override
  public List<ParkingTickets> findTicketsWithExpiredPii(final OffsetDateTime cutoff) {
    return super.repository.findExpiredPiiTickets(RETENTION_ELIGIBLE_STATUSES, cutoff)
      .stream()
      .map(super::toEntity)
      .toList();
  }
}
