package dev.angelcorzo.nivo.domain.usecase.ticket;

import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.enums.ParkingTicketStatus;
import dev.angelcorzo.nivo.domain.model.parkingtickets.enums.PlateCountry;
import dev.angelcorzo.nivo.domain.model.parkingtickets.exceptions.UnplatedVehiclePhotoRequiredException;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.UnplatedTicketSequenceGateway;
import dev.angelcorzo.nivo.domain.model.parkingtickets.valueobjects.Plate;
import dev.angelcorzo.nivo.domain.model.parkingtickets.valueobjects.SlotSnapshot;
import dev.angelcorzo.nivo.domain.model.rates.Rates;
import dev.angelcorzo.nivo.domain.model.rates.exceptions.RateNotFoundException;
import dev.angelcorzo.nivo.domain.model.rates.gateways.RatesRepository;
import dev.angelcorzo.nivo.domain.model.rates.valueobject.RateReference;
import dev.angelcorzo.nivo.domain.model.slots.Slots;
import dev.angelcorzo.nivo.domain.model.slots.enums.SlotStatus;
import dev.angelcorzo.nivo.domain.model.slots.excetions.SlotCannotBeModifiedException;
import dev.angelcorzo.nivo.domain.model.slots.excetions.SlotNotFoundException;
import dev.angelcorzo.nivo.domain.model.slots.gateways.SlotsRepository;
import dev.angelcorzo.nivo.domain.model.slots.valueobject.SlotsReference;
import dev.angelcorzo.nivo.domain.model.tenants.exceptions.TenantNotExistsException;
import dev.angelcorzo.nivo.domain.model.tenants.gateways.TenantsRepository;
import dev.angelcorzo.nivo.domain.model.tenants.valueobject.TenantReference;
import dev.angelcorzo.nivo.domain.model.users.Users;
import dev.angelcorzo.nivo.domain.model.users.gateways.UsersRepository;
import dev.angelcorzo.nivo.domain.model.users.valueobject.UserReference;
import dev.angelcorzo.nivo.domain.usecase.notification.notifier.TicketNotifier;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.RequiredArgsConstructor;

/**
 * Registers a vehicle check-in, validates tenant ownership of the slot and tariff rate, validates or generates the
 * plate/unplated ticket code, transitions the slot to {@code OCCUPIED}, persists the {@code OPEN} ticket, and notifies
 * registered drivers.
 */
@RequiredArgsConstructor
public class CheckinVehicleUseCase {
  private final ParkingTicketsRepository parkingTicketsRepository;
  private final TenantsRepository tenantsRepository;
  private final UsersRepository usersRepository;
  private final SlotsRepository slotsRepository;
  private final RatesRepository ratesRepository;
  private final TicketNotifier ticketNotifier;
  private final UnplatedTicketSequenceGateway unplatedTicketSequenceGateway;

  /**
   * Executes vehicle check-in on an active {@code AVAILABLE} slot and opens a new parking ticket.
   *
   * @param command
   *          check-in command containing slot, tenant, rate, plate/country, and optional contact/photo metadata
   * @return newly opened parking ticket
   * @throws SlotNotFoundException
   *           if the slot does not exist or belongs to another tenant
   * @throws SlotCannotBeModifiedException
   *           if the slot is inactive or not {@code AVAILABLE}
   * @throws TenantNotExistsException
   *           if the tenant does not exist
   * @throws RateNotFoundException
   *           if the rate does not exist, is soft-deleted, or belongs to another tenant
   * @throws UnplatedVehiclePhotoRequiredException
   *           if {@code plateCountry} is {@code UNPLATED} without a photo URL
   */
  public ParkingTickets execute(final CreatedParkingTicket command) {
    final Slots slot = this.slotsRepository.findById(command.slotId())
      .orElseThrow(() -> new SlotNotFoundException(command.slotId()));

    if (slot.getTenant() != null && !command.tenantId().equals(slot.getTenant().id())) {
      throw new SlotNotFoundException(command.slotId());
    }

    if (slot.getStatus() != SlotStatus.AVAILABLE || !slot.isActive()) {
      throw new SlotCannotBeModifiedException(
        "Slot cannot be used for check-in because it is not available: " + slot.getId(),
        List.of(slot.getId()));
    }

    this.validate(command);

    final PlateCountry country = command.plateCountry() != null ? command.plateCountry() : PlateCountry.CO;

    final String resolvedPlate;
    if (country == PlateCountry.UNPLATED) {
      if (command.photoUrl() == null || command.photoUrl().isBlank()) {
        throw new UnplatedVehiclePhotoRequiredException();
      }
      final UUID parkingLotId = slot.getParking() != null ? slot.getParking().id() : null;
      resolvedPlate = this.unplatedTicketSequenceGateway.nextTicketCode(parkingLotId);
    } else {
      final Plate plateVo = Plate.of(command.plate(), country);
      resolvedPlate = plateVo.getValue();
    }

    slot.setStatus(SlotStatus.OCCUPIED);
    final Slots savedSlot = this.slotsRepository.save(slot);

    final Users user = this.getUser(command.email(), command.tenantId());

    final ParkingTickets parkingTicket = ParkingTickets.builder()
      .slot(SlotsReference.of(savedSlot))
      .slotSnapshot(SlotSnapshot.from(slot))
      .tenant(TenantReference.of(this.tenantsRepository.getReferenceById(command.tenantId())))
      .user(UserReference.of(user))
      .rate(RateReference.of(this.ratesRepository.getReferenceById(command.rateId())))
      .entryTime(OffsetDateTime.now())
      .licensePlate(resolvedPlate)
      .plateCountry(country)
      .photoUrl(command.photoUrl())
      .phoneNumber(command.phoneNumber())
      .status(ParkingTicketStatus.OPEN)
      .build();

    final ParkingTickets ticket = this.parkingTicketsRepository.save(parkingTicket);

    final boolean hasPhoneNumber = ticket.getPhoneNumber() != null && !ticket.getPhoneNumber().isBlank();
    if (user != null || hasPhoneNumber) {
      this.ticketNotifier.notifyTicketOpened(ticket);
    }

    return ticket;
  }

  private void validate(final CreatedParkingTicket ticket) {
    if (!this.tenantsRepository.existsById(ticket.tenantId())) {
      throw new TenantNotExistsException(ticket.tenantId());
    }
    final Rates rate = this.ratesRepository.findById(ticket.rateId())
      .orElseThrow(() -> new RateNotFoundException(ticket.rateId()));
    if (rate.getDeletedAt() != null
      || (rate.getTenant() != null && !ticket.tenantId().equals(rate.getTenant().id()))) {
      throw new RateNotFoundException(ticket.rateId());
    }
  }

  private Users getUser(final String email, final UUID tenantId) {
    if (email == null || email.isBlank()) {
      return null;
    }

    return this.usersRepository.findByEmailAndTenantId(email, tenantId).orElse(null);
  }

  @Builder(toBuilder = true)
  public record CreatedParkingTicket(UUID slotId, UUID tenantId, String email, UUID rateId, String plate,
    PlateCountry plateCountry, String photoUrl, String phoneNumber) {

    public CreatedParkingTicket(final UUID slotId, final UUID tenantId, final String email, final UUID rateId,
      final String plate) {
      this(slotId, tenantId, email, rateId, plate, PlateCountry.CO, null, null);
    }
  }
}
