package dev.angelcorzo.nivo.domain.usecase.notification.notifier;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.TicketClosedData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.TicketOpenedData;
import dev.angelcorzo.nivo.domain.model.commons.valueobjects.AppProperties;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.usecase.notification.SendNotificationsUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DefaultTicketNotifier implements TicketNotifier {
  private static final String DEFAULT_GUEST_NAME = "Cliente";
  private static final String DEFAULT_CLOSED_SUMMARY = "Salida registrada";

  private final SendNotificationsUseCase sendNotificationsUseCase;
  private final AppProperties appProperties;
  private final AuthenticationContextGateway authenticationContextGateway;

  @Override
  public void notifyTicketOpened(final ParkingTickets ticket) {
    if (ticket == null || ticket.getTenant() == null) {
      return;
    }

    final String email = this.resolveEmail(ticket);
    final String phone = this.resolvePhone(ticket);
    if (email == null && phone == null) {
      return;
    }

    final UUID recipientUserId = ticket.getUser() != null ? ticket.getUser().id() : null;
    final UUID actorUserId = this.resolveActorUserId(recipientUserId);
    if (actorUserId == null) {
      return;
    }

    final String createdAt = ticket.getCreatedAt() != null
      ? ticket.getCreatedAt().toString()
      : (ticket.getEntryTime() != null ? ticket.getEntryTime().toString() : null);

    final TicketOpenedData content = TicketOpenedData.builder()
      .userName(this.resolveUserName(ticket))
      .ticketNumber(ticket.getId() != null ? ticket.getId().toString() : null)
      .ticketSubject(ticket.getLicensePlate())
      .createdAt(createdAt)
      .ctaUrl(this.appProperties.getCtaUrl())
      .companyName(this.appProperties.getCompanyName())
      .supportUrl(this.appProperties.getSupportUrl())
      .socialUrl(this.appProperties.getSocialUrl())
      .unsubscribeUrl(this.appProperties.getUnsubscribeUrl())
      .companyAddress(this.appProperties.getAddressCompany())
      .build();

    if (email != null) {
      this.sendNotificationsUseCase.send(NotificationEvents.TICKET_OPENED, NotificationsChannel.EMAIL,
        email, content, ticket.getTenant().id(), actorUserId, recipientUserId);
    }

    if (phone != null) {
      this.sendNotificationsUseCase.send(NotificationEvents.TICKET_OPENED, NotificationsChannel.WHATSAPP,
        phone, content, ticket.getTenant().id(), actorUserId, recipientUserId);
    }
  }

  @Override
  public void notifyTicketClosed(final ParkingTickets ticket) {
    if (ticket == null || ticket.getTenant() == null) {
      return;
    }

    final String email = this.resolveEmail(ticket);
    final String phone = this.resolvePhone(ticket);
    if (email == null && phone == null) {
      return;
    }

    final UUID recipientUserId = ticket.getUser() != null ? ticket.getUser().id() : null;
    final UUID actorUserId = this.resolveActorUserId(recipientUserId);
    if (actorUserId == null) {
      return;
    }

    final String closedAt = ticket.getClosedAt() != null
      ? ticket.getClosedAt().toString()
      : (ticket.getExitTime() != null ? ticket.getExitTime().toString() : null);

    final TicketClosedData content = TicketClosedData.builder()
      .userName(this.resolveUserName(ticket))
      .ticketNumber(ticket.getId() != null ? ticket.getId().toString() : null)
      .ticketSubject(ticket.getLicensePlate())
      .resolutionSummary(this.buildResolutionSummary(ticket))
      .closedAt(closedAt)
      .ctaUrl(this.appProperties.getCtaUrl())
      .companyName(this.appProperties.getCompanyName())
      .supportUrl(this.appProperties.getSupportUrl())
      .socialUrl(this.appProperties.getSocialUrl())
      .unsubscribeUrl(this.appProperties.getUnsubscribeUrl())
      .companyAddress(this.appProperties.getAddressCompany())
      .build();

    if (email != null) {
      this.sendNotificationsUseCase.send(NotificationEvents.TICKET_CLOSED, NotificationsChannel.EMAIL,
        email, content, ticket.getTenant().id(), actorUserId, recipientUserId);
    }

    if (phone != null) {
      this.sendNotificationsUseCase.send(NotificationEvents.TICKET_CLOSED, NotificationsChannel.WHATSAPP,
        phone, content, ticket.getTenant().id(), actorUserId, recipientUserId);
    }
  }

  private String resolveUserName(final ParkingTickets ticket) {
    if (ticket.getUser() != null && ticket.getUser().fullName() != null && !ticket.getUser().fullName().isBlank()) {
      return ticket.getUser().fullName();
    }
    return DEFAULT_GUEST_NAME;
  }

  private String resolveEmail(final ParkingTickets ticket) {
    if (ticket.getUser() != null && ticket.getUser().email() != null && !ticket.getUser().email().isBlank()) {
      return ticket.getUser().email();
    }
    return null;
  }

  private String resolvePhone(final ParkingTickets ticket) {
    if (ticket.getPhoneNumber() != null && !ticket.getPhoneNumber().isBlank()) {
      return ticket.getPhoneNumber();
    }
    if (ticket.getUser() != null && ticket.getUser().contactInfo() != null
      && !ticket.getUser().contactInfo().isBlank()) {
      return ticket.getUser().contactInfo();
    }
    return null;
  }

  private String buildResolutionSummary(final ParkingTickets ticket) {
    if (ticket.getTotalToCharge() != null) {
      final String currency = this.appProperties.getCurrency() != null ? this.appProperties.getCurrency() : "COP";
      return "Total: " + ticket.getTotalToCharge().toPlainString() + " " + currency;
    }
    return DEFAULT_CLOSED_SUMMARY;
  }

  private UUID resolveActorUserId(final UUID recipientUserId) {
    if (recipientUserId != null) {
      return recipientUserId;
    }
    try {
      return this.authenticationContextGateway != null
        ? this.authenticationContextGateway.getCurrentUserId()
        : null;
    } catch (final RuntimeException ex) {
      return null;
    }
  }
}
