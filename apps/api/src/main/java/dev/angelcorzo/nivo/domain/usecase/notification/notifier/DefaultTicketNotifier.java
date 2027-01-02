package dev.angelcorzo.nivo.domain.usecase.notification.notifier;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.TicketClosedData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.TicketOpenedData;
import dev.angelcorzo.nivo.domain.model.commons.valueobjects.AppProperties;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.usecase.notification.SendNotificationsUseCase;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DefaultTicketNotifier implements TicketNotifier {
  private static final String DEFAULT_CLOSED_SUMMARY = "Salida registrada";

  private final SendNotificationsUseCase sendNotificationsUseCase;
  private final AppProperties appProperties;
  private final AuthenticationContextGateway authenticationContextGateway;

  @Override
  public void notifyTicketOpened(final ParkingTickets ticket) {
    if (ticket == null || ticket.getTenant() == null) {
      return;
    }

    NotificationDispatchSupport.dispatch(
      this.sendNotificationsUseCase,
      NotificationEvents.TICKET_OPENED,
      ticket.getTenant().id(),
      ticket.getUser(),
      ticket.getPhoneNumber(),
      this.authenticationContextGateway,
      () -> TicketOpenedData.builder()
        .userName(NotificationDispatchSupport.resolveUserName(ticket.getUser()))
        .ticketNumber(NotificationDisplayFormatter.formatTicketNumber(ticket.getId()))
        .ticketSubject(ticket.getLicensePlate())
        .createdAt(NotificationDisplayFormatter.formatDateTime(
          ticket.getCreatedAt() != null ? ticket.getCreatedAt() : ticket.getEntryTime()))
        .ctaUrl(this.appProperties.getCtaUrl())
        .companyName(this.appProperties.getCompanyName())
        .supportUrl(this.appProperties.getSupportUrl())
        .socialUrl(this.appProperties.getSocialUrl())
        .unsubscribeUrl(this.appProperties.getUnsubscribeUrl())
        .companyAddress(this.appProperties.getAddressCompany())
        .build());
  }

  @Override
  public void notifyTicketClosed(final ParkingTickets ticket) {
    this.notifyTicketClosed(ticket, true);
  }

  @Override
  public void notifyTicketClosed(final ParkingTickets ticket, final boolean includeWhatsApp) {
    if (ticket == null || ticket.getTenant() == null) {
      return;
    }

    NotificationDispatchSupport.dispatch(
      this.sendNotificationsUseCase,
      NotificationEvents.TICKET_CLOSED,
      ticket.getTenant().id(),
      ticket.getUser(),
      ticket.getPhoneNumber(),
      includeWhatsApp,
      this.authenticationContextGateway,
      () -> TicketClosedData.builder()
        .userName(NotificationDispatchSupport.resolveUserName(ticket.getUser()))
        .ticketNumber(NotificationDisplayFormatter.formatTicketNumber(ticket.getId()))
        .ticketSubject(ticket.getLicensePlate())
        .resolutionSummary(this.buildResolutionSummary(ticket))
        .closedAt(NotificationDisplayFormatter.formatDateTime(
          ticket.getClosedAt() != null ? ticket.getClosedAt() : ticket.getExitTime()))
        .ctaUrl(this.appProperties.getCtaUrl())
        .companyName(this.appProperties.getCompanyName())
        .supportUrl(this.appProperties.getSupportUrl())
        .socialUrl(this.appProperties.getSocialUrl())
        .unsubscribeUrl(this.appProperties.getUnsubscribeUrl())
        .companyAddress(this.appProperties.getAddressCompany())
        .build());
  }

  private String buildResolutionSummary(final ParkingTickets ticket) {
    if (ticket.getTotalToCharge() != null) {
      final String currency = this.appProperties.getCurrency() != null ? this.appProperties.getCurrency() : "COP";
      return "Total: " + ticket.getTotalToCharge().toPlainString() + " " + currency;
    }
    return DEFAULT_CLOSED_SUMMARY;
  }
}
