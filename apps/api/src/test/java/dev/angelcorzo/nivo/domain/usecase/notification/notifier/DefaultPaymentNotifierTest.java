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
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.PaymentCheckoutData;
import dev.angelcorzo.nivo.domain.model.commons.notifications.valueobjects.PaymentCompletedData;
import dev.angelcorzo.nivo.domain.model.commons.valueobjects.AppProperties;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.payments.Payments;
import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentsMethods;
import dev.angelcorzo.nivo.domain.model.tenants.valueobject.TenantReference;
import dev.angelcorzo.nivo.domain.model.users.enums.Roles;
import dev.angelcorzo.nivo.domain.model.users.valueobject.UserReference;
import dev.angelcorzo.nivo.domain.usecase.notification.SendNotificationsUseCase;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceDetailed;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceLine;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@DisplayName("DefaultPaymentNotifier Tests")
class DefaultPaymentNotifierTest {

  private SendNotificationsUseCase sendNotificationsUseCase;
  private AppProperties appProperties;
  private AuthenticationContextGateway authenticationContextGateway;
  private DefaultPaymentNotifier notifier;

  private final UUID tenantId = UUID.randomUUID();
  private final UUID userId = UUID.randomUUID();
  private final UUID operatorId = UUID.randomUUID();
  private final UserReference user = new UserReference(userId, "Jane Doe", "jane@example.com", Roles.DRIVER,
    "+573009876543");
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

    notifier = new DefaultPaymentNotifier(sendNotificationsUseCase, appProperties, authenticationContextGateway);
  }

  @Nested
  @DisplayName("notifyPaymentCheckout")
  class NotifyPaymentCheckout {

    @Test
    @DisplayName("Should send EMAIL and WHATSAPP when payment and user are present")
    void shouldSendNotificationWhenPaymentAndUserArePresent() {
      final PriceDetailed priceDetailed = PriceDetailed.of("Standard Rate");
      priceDetailed.addLine(PriceLine.of("Parking Fee", new BigDecimal("15.00")));

      final Payments payment = Payments.builder()
        .tenant(tenant)
        .user(user)
        .externalPaymentId("EXT-12345")
        .amount(new BigDecimal("15.00"))
        .checkoutExpiresAt(OffsetDateTime.of(2026, 12, 23, 22, 15, 0, 0, ZoneOffset.UTC))
        .checkoutUrl("https://checkout.example.com/pay")
        .build();

      notifier.notifyPaymentCheckout(payment, priceDetailed, "Payment for ticket");

      final ArgumentCaptor<PaymentCheckoutData> dataCaptor = ArgumentCaptor.forClass(PaymentCheckoutData.class);
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.PAYMENT_CHECKOUT),
        eq(NotificationsChannel.EMAIL), eq("jane@example.com"), dataCaptor.capture(), eq(tenantId),
        eq(userId), eq(userId));
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.PAYMENT_CHECKOUT),
        eq(NotificationsChannel.WHATSAPP), eq("+573009876543"), any(PaymentCheckoutData.class), eq(tenantId),
        eq(userId), eq(userId));
      assertThat(dataCaptor.getValue().dueDate()).isEqualTo("23/12/2026 17:15");
    }

    @Test
    @DisplayName("Should send WHATSAPP for walk-in payment using ticket phoneNumber and operator actorUserId")
    void shouldSendWhatsAppForWalkInPaymentCheckout() {
      when(authenticationContextGateway.getCurrentUserId()).thenReturn(operatorId);
      final PriceDetailed priceDetailed = PriceDetailed.of("Standard Rate");
      final ParkingTickets ticket = ParkingTickets.builder().phoneNumber("+573001234567").build();

      final Payments payment = Payments.builder()
        .tenant(tenant)
        .user(null)
        .parkingTicket(ticket)
        .externalPaymentId("EXT-999")
        .amount(new BigDecimal("12000"))
        .checkoutUrl("https://checkout.example.com/pay/999")
        .build();

      notifier.notifyPaymentCheckout(payment, priceDetailed, "Payment for ticket");

      verify(sendNotificationsUseCase).send(eq(NotificationEvents.PAYMENT_CHECKOUT),
        eq(NotificationsChannel.WHATSAPP), eq("+573001234567"), any(PaymentCheckoutData.class), eq(tenantId),
        eq(operatorId), isNull());
    }

    @Test
    @DisplayName("Should not send notification when payment is null")
    void shouldNotSendNotificationWhenPaymentIsNull() {
      final PriceDetailed priceDetailed = PriceDetailed.of("Standard Rate");

      notifier.notifyPaymentCheckout(null, priceDetailed, "Payment for ticket");

      verifyNoInteractions(sendNotificationsUseCase);
    }

    @Test
    @DisplayName("Should not send notification when both user and ticket phoneNumber are missing")
    void shouldNotSendNotificationWhenPaymentUserIsNull() {
      final PriceDetailed priceDetailed = PriceDetailed.of("Standard Rate");

      final Payments payment = Payments.builder()
        .tenant(tenant)
        .user(null)
        .externalPaymentId("EXT-12345")
        .amount(new BigDecimal("15.00"))
        .build();

      notifier.notifyPaymentCheckout(payment, priceDetailed, "Payment for ticket");

      verifyNoInteractions(sendNotificationsUseCase);
    }
  }

  @Nested
  @DisplayName("notifyPaymentCompleted")
  class NotifyPaymentCompleted {

    @Test
    @DisplayName("Should send only EMAIL and skip WHATSAPP for EFFECTIVE cash payment")
    void shouldSendNotificationWhenPaymentAndUserArePresent() {
      final Payments payment = Payments.builder()
        .tenant(tenant)
        .user(user)
        .externalPaymentId("EXT-12345")
        .amount(new BigDecimal("25.00"))
        .paymentMethod(PaymentsMethods.EFFECTIVE)
        .paymentDate(OffsetDateTime.of(2026, 12, 23, 21, 45, 0, 0, ZoneOffset.UTC))
        .build();

      notifier.notifyPaymentCompleted(payment);

      final ArgumentCaptor<PaymentCompletedData> dataCaptor = ArgumentCaptor.forClass(PaymentCompletedData.class);
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.PAYMENT_COMPLETED),
        eq(NotificationsChannel.EMAIL), eq("jane@example.com"), dataCaptor.capture(), eq(tenantId),
        eq(userId), eq(userId));
      verify(sendNotificationsUseCase, never()).send(eq(NotificationEvents.PAYMENT_COMPLETED),
        eq(NotificationsChannel.WHATSAPP), any(), any(), any(), any(), any());
      assertThat(dataCaptor.getValue().paymentCurrency()).isEqualTo("COP");
      assertThat(dataCaptor.getValue().paymentMethod()).isEqualTo("Efectivo");
      assertThat(dataCaptor.getValue().paymentDate()).isEqualTo("23/12/2026 16:45");
    }

    @Test
    @DisplayName("Should format PAY_LINK payment method as Spanish label")
    void shouldFormatPayLinkPaymentMethod() {
      final Payments payment = Payments.builder()
        .tenant(tenant)
        .user(user)
        .externalPaymentId("EXT-999")
        .amount(new BigDecimal("12000"))
        .paymentMethod(PaymentsMethods.PAY_LINK)
        .paymentDate(OffsetDateTime.of(2026, 12, 23, 21, 45, 0, 0, ZoneOffset.UTC))
        .build();

      notifier.notifyPaymentCompleted(payment);

      final ArgumentCaptor<PaymentCompletedData> dataCaptor = ArgumentCaptor.forClass(PaymentCompletedData.class);
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.PAYMENT_COMPLETED),
        eq(NotificationsChannel.WHATSAPP), eq("+573009876543"), dataCaptor.capture(), eq(tenantId),
        eq(userId), eq(userId));
      assertThat(dataCaptor.getValue().paymentMethod()).isEqualTo("Link de pago");
    }

    @Test
    @DisplayName("Should fallback to EFF-<id> payment reference when externalPaymentId is missing on cash payment")
    void shouldFallbackToEffReferenceForCashPayment() {
      final UUID paymentId = UUID.randomUUID();
      final Payments payment = Payments.builder()
        .id(paymentId)
        .tenant(tenant)
        .user(user)
        .amount(new BigDecimal("20000"))
        .paymentMethod(PaymentsMethods.EFFECTIVE)
        .paymentDate(OffsetDateTime.of(2026, 12, 23, 21, 45, 0, 0, ZoneOffset.UTC))
        .build();

      notifier.notifyPaymentCompleted(payment);

      final ArgumentCaptor<PaymentCompletedData> dataCaptor = ArgumentCaptor.forClass(PaymentCompletedData.class);
      verify(sendNotificationsUseCase).send(eq(NotificationEvents.PAYMENT_COMPLETED),
        eq(NotificationsChannel.EMAIL), eq("jane@example.com"), dataCaptor.capture(), eq(tenantId),
        eq(userId), eq(userId));
      verify(sendNotificationsUseCase, never()).send(eq(NotificationEvents.PAYMENT_COMPLETED),
        eq(NotificationsChannel.WHATSAPP), any(), any(), any(), any(), any());
      assertThat(dataCaptor.getValue().paymentReference()).isEqualTo("EFF-" + paymentId);
    }

    @Test
    @DisplayName("Should not send notification when payment is null")
    void shouldNotSendNotificationWhenPaymentIsNull() {
      notifier.notifyPaymentCompleted(null);

      verifyNoInteractions(sendNotificationsUseCase);
    }

    @Test
    @DisplayName("Should not send notification when both user and ticket phoneNumber are missing")
    void shouldNotSendNotificationWhenPaymentUserIsNull() {
      final Payments payment = Payments.builder()
        .tenant(tenant)
        .user(null)
        .externalPaymentId("EXT-12345")
        .amount(new BigDecimal("25.00"))
        .build();

      notifier.notifyPaymentCompleted(payment);

      verifyNoInteractions(sendNotificationsUseCase);
    }
  }
}
