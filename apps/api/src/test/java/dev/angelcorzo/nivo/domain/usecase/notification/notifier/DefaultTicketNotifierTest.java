package dev.angelcorzo.nivo.domain.usecase.notification.notifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationEvents;
import dev.angelcorzo.nivo.domain.model.commons.notifications.enums.NotificationsChannel;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.TicketClosedData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.TicketOpenedData;
import dev.angelcorzo.nivo.domain.model.commons.valueobjects.AppProperties;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.tenants.valueobject.TenantReference;
import dev.angelcorzo.nivo.domain.model.users.enums.Roles;
import dev.angelcorzo.nivo.domain.model.users.valueobject.UserReference;
import dev.angelcorzo.nivo.domain.usecase.notification.SendNotificationsUseCase;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@DisplayName("DefaultTicketNotifier Tests")
class DefaultTicketNotifierTest {

  private SendNotificationsUseCase sendNotificationsUseCase;
  private AppProperties appProperties;
  private AuthenticationContextGateway authenticationContextGateway;
  private DefaultTicketNotifier notifier;

  private final UUID tenantId = UUID.randomUUID();
  private final UUID userId = UUID.randomUUID();
  private final UUID operatorId = UUID.randomUUID();
  private final UUID ticketId = UUID.randomUUID();
  private final UserReference user = new UserReference(userId, "John Doe", "john@example.com", Roles.DRIVER,
    "+573001112233");
  private final TenantReference tenant = new TenantReference(tenantId, "Tenant Name");

  @BeforeEach
  void setUp() {
    sendNotificationsUseCase = mock(SendNotificationsUseCase.class);
    appProperties = mock(AppProperties.class);
    authenticationContextGateway = mock(AuthenticationContextGateway.class);
    when(appProperties.getCurrency()).thenReturn("COP");
    when(appProperties.getCtaUrl()).thenReturn("https://cta.example.com");
    when(appProperties.getCompanyName()).thenReturn("Nivo Inc");
    when(appProperties.getSupportUrl()).thenReturn("https://support.example.com");
    when(appProperties.getSocialUrl()).thenReturn("https://social.example.com");
    when(appProperties.getUnsubscribeUrl()).thenReturn("https://unsubscribe.example.com");
    when(appProperties.getAddressCompany()).thenReturn("123 Street");

    notifier = new DefaultTicketNotifier(sendNotificationsUseCase, appProperties, authenticationContextGateway);
  }

  @Nested
  @DisplayName("notifyTicketOpened")
  class NotifyTicketOpened {

    @Test
    @DisplayName("Should send EMAIL and WHATSAPP with formatted ticketNumber and Bogota date when ticket and user are present")
    void shouldSendNotificationWhenTicketAndUserArePresent() {
      final UUID fixedTicketId = UUID.fromString("8f4a21bc-1234-4567-89ab-cdef01234567");
      final ParkingTickets ticket = ParkingTickets.builder()
        .id(fixedTicketId)
        .licensePlate("ABC-123")
        .phoneNumber("+573009998877")
        .tenant(tenant)
        .user(user)
        .createdAt(OffsetDateTime.of(2026, 12, 23, 19, 30, 0, 0, ZoneOffset.UTC))
        .build();

      notifier.notifyTicketOpened(ticket);

      final ArgumentCaptor<TicketOpenedData> dataCaptor = ArgumentCaptor.forClass(TicketOpenedData.class);
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.TICKET_OPENED), eq(NotificationsChannel.EMAIL),
        eq("john@example.com"), any(TicketOpenedData.class), eq(tenantId), eq(userId), eq(userId));
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.TICKET_OPENED), eq(NotificationsChannel.WHATSAPP),
        eq("+573009998877"), dataCaptor.capture(), eq(tenantId), eq(userId), eq(userId));
      assertThat(dataCaptor.getValue().ticketNumber()).isEqualTo("TCK-8F4A21BC");
      assertThat(dataCaptor.getValue().createdAt()).isEqualTo("23/12/2026 14:30");
    }

    @Test
    @DisplayName("Should fallback to user contactInfo for WHATSAPP when ticket phoneNumber is absent")
    void shouldFallbackToUserContactInfoForWhatsApp() {
      final ParkingTickets ticket = ParkingTickets.builder()
        .id(ticketId)
        .licensePlate("ABC-123")
        .tenant(tenant)
        .user(user)
        .createdAt(OffsetDateTime.now())
        .build();

      notifier.notifyTicketOpened(ticket);

      verify(sendNotificationsUseCase).send(eq(NotificationEvents.TICKET_OPENED), eq(NotificationsChannel.WHATSAPP),
        eq("+573001112233"), any(TicketOpenedData.class), eq(tenantId), eq(userId), eq(userId));
    }

    @Test
    @DisplayName("Should send WHATSAPP for walk-in guest using authenticated operator as actorUserId")
    void shouldSendWhatsAppForWalkInGuestWithPhoneNumber() {
      when(authenticationContextGateway.getCurrentUserId()).thenReturn(operatorId);

      final ParkingTickets ticket = ParkingTickets.builder()
        .id(ticketId)
        .licensePlate("XYZ-789")
        .phoneNumber("+573001234567")
        .tenant(tenant)
        .user(null)
        .entryTime(OffsetDateTime.now())
        .build();

      notifier.notifyTicketOpened(ticket);

      final ArgumentCaptor<TicketOpenedData> dataCaptor = ArgumentCaptor.forClass(TicketOpenedData.class);
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.TICKET_OPENED), eq(NotificationsChannel.WHATSAPP),
        eq("+573001234567"), dataCaptor.capture(), eq(tenantId), eq(operatorId), isNull());
      assertThat(dataCaptor.getValue().userName()).isEmpty();
    }

    @Test
    @DisplayName("Should not send notification when ticket is null")
    void shouldNotSendNotificationWhenTicketIsNull() {
      notifier.notifyTicketOpened(null);

      verifyNoInteractions(sendNotificationsUseCase);
    }

    @Test
    @DisplayName("Should not send notification when both user and phoneNumber are missing")
    void shouldNotSendNotificationWhenTicketUserIsNull() {
      final ParkingTickets ticket = ParkingTickets.builder()
        .id(ticketId)
        .licensePlate("ABC-123")
        .tenant(tenant)
        .user(null)
        .build();

      notifier.notifyTicketOpened(ticket);

      verifyNoInteractions(sendNotificationsUseCase);
    }
  }

  @Nested
  @DisplayName("notifyTicketClosed")
  class NotifyTicketClosed {

    @Test
    @DisplayName("Should send EMAIL and WHATSAPP with formatted ticketNumber, closedAt, and resolutionSummary")
    void shouldSendNotificationWhenTicketAndUserArePresent() {
      final UUID fixedTicketId = UUID.fromString("8f4a21bc-1234-4567-89ab-cdef01234567");
      final ParkingTickets ticket = ParkingTickets.builder()
        .id(fixedTicketId)
        .licensePlate("ABC-123")
        .phoneNumber("+573009998877")
        .totalToCharge(new BigDecimal("12000"))
        .tenant(tenant)
        .user(user)
        .closedAt(OffsetDateTime.of(2026, 12, 23, 21, 45, 0, 0, ZoneOffset.UTC))
        .build();

      notifier.notifyTicketClosed(ticket);

      final ArgumentCaptor<TicketClosedData> dataCaptor = ArgumentCaptor.forClass(TicketClosedData.class);
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.TICKET_CLOSED), eq(NotificationsChannel.EMAIL),
        eq("john@example.com"), dataCaptor.capture(), eq(tenantId), eq(userId), eq(userId));
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.TICKET_CLOSED), eq(NotificationsChannel.WHATSAPP),
        eq("+573009998877"), any(TicketClosedData.class), eq(tenantId), eq(userId), eq(userId));
      assertThat(dataCaptor.getValue().resolutionSummary()).isEqualTo("Total: 12000 COP");
      assertThat(dataCaptor.getValue().ticketNumber()).isEqualTo("TCK-8F4A21BC");
      assertThat(dataCaptor.getValue().closedAt()).isEqualTo("23/12/2026 16:45");
    }

    @Test
    @DisplayName("Should send only EMAIL and skip WHATSAPP when includeWhatsApp is false")
    void shouldSkipWhatsAppWhenIncludeWhatsAppIsFalse() {
      final ParkingTickets ticket = ParkingTickets.builder()
        .id(ticketId)
        .licensePlate("ABC-123")
        .phoneNumber("+573009998877")
        .totalToCharge(new BigDecimal("12000"))
        .tenant(tenant)
        .user(user)
        .closedAt(OffsetDateTime.of(2026, 12, 23, 21, 45, 0, 0, ZoneOffset.UTC))
        .build();

      notifier.notifyTicketClosed(ticket, false);

      verify(sendNotificationsUseCase).send(eq(NotificationEvents.TICKET_CLOSED), eq(NotificationsChannel.EMAIL),
        eq("john@example.com"), any(TicketClosedData.class), eq(tenantId), eq(userId), eq(userId));
      verify(sendNotificationsUseCase, never()).send(eq(NotificationEvents.TICKET_CLOSED),
        eq(NotificationsChannel.WHATSAPP), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Should not send notification when ticket is null")
    void shouldNotSendNotificationWhenTicketIsNull() {
      notifier.notifyTicketClosed(null);

      verifyNoInteractions(sendNotificationsUseCase);
    }

    @Test
    @DisplayName("Should not send notification when both user and phoneNumber are missing")
    void shouldNotSendNotificationWhenTicketUserIsNull() {
      final ParkingTickets ticket = ParkingTickets.builder()
        .id(ticketId)
        .licensePlate("ABC-123")
        .tenant(tenant)
        .user(null)
        .build();

      notifier.notifyTicketClosed(ticket);

      verifyNoInteractions(sendNotificationsUseCase);
    }
  }
}
