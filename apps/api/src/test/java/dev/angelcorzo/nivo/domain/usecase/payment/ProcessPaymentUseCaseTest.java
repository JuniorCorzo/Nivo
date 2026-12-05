package dev.angelcorzo.nivo.domain.usecase.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.angelcorzo.nivo.domain.model.commons.result.Result;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.payments.Payments;
import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentStatus;
import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentsMethods;
import dev.angelcorzo.nivo.domain.model.payments.exceptions.PaymentError;
import dev.angelcorzo.nivo.domain.model.payments.exceptions.ProcessPaymentException;
import dev.angelcorzo.nivo.domain.model.payments.gateways.PaymentProviderGateway;
import dev.angelcorzo.nivo.domain.model.payments.gateways.PaymentsRepository;
import dev.angelcorzo.nivo.domain.model.payments.valueobject.ProviderMetadata;
import dev.angelcorzo.nivo.domain.model.payments.valueobject.check_out.CheckOut;
import dev.angelcorzo.nivo.domain.model.payments.valueobject.check_out.NoSendCheckOut;
import dev.angelcorzo.nivo.domain.model.transactions.gateways.TransactionsRepository;
import dev.angelcorzo.nivo.domain.usecase.notification.notifier.PaymentNotifier;
import dev.angelcorzo.nivo.domain.usecase.notification.notifier.TicketNotifier;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceDetailed;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceLine;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ProcessPaymentUseCase Tests")
class ProcessPaymentUseCaseTest {

  private PaymentsRepository paymentsRepository;
  private ParkingTicketsRepository parkingTicketsRepository;
  private PaymentProviderGateway paymentProviderGateway;
  private TransactionsRepository transactionsRepository;
  private PaymentNotifier paymentNotifier;
  private TicketNotifier ticketNotifier;
  private ProcessPaymentUseCase useCase;

  @BeforeEach
  void setUp() {
    paymentsRepository = mock(PaymentsRepository.class);
    parkingTicketsRepository = mock(ParkingTicketsRepository.class);
    paymentProviderGateway = mock(PaymentProviderGateway.class);
    transactionsRepository = mock(TransactionsRepository.class);
    paymentNotifier = mock(PaymentNotifier.class);
    ticketNotifier = mock(TicketNotifier.class);

    useCase = new ProcessPaymentUseCase(paymentsRepository, parkingTicketsRepository, paymentProviderGateway,
      transactionsRepository, paymentNotifier, ticketNotifier);
  }

  private PriceDetailed createSamplePriceDetailed(BigDecimal amount) {
    PriceDetailed price = PriceDetailed.of("Hourly Rate");
    price.addLine(new PriceLine("Hourly Rate", amount));
    return price;
  }

  @Nested
  @DisplayName("Existing Payment Idempotency")
  class IdempotencyTests {

    @Test
    @DisplayName("Should return existing payment if one already exists for the ticket")
    void shouldReturnExistingPaymentWhenFound() {
      // Arrange
      UUID ticketId = UUID.randomUUID();
      ParkingTickets ticket = ParkingTickets.builder().id(ticketId).build();
      Payments existingPayment = Payments.builder()
        .id(UUID.randomUUID())
        .parkingTicket(ticket)
        .amount(BigDecimal.valueOf(10000))
        .status(PaymentStatus.PAID)
        .build();

      when(paymentsRepository.findByParkingTicketId(ticketId)).thenReturn(Optional.of(existingPayment));

      CheckOut checkOut = new NoSendCheckOut(ticketId, UUID.randomUUID(), PaymentsMethods.EFFECTIVE);
      PriceDetailed price = createSamplePriceDetailed(BigDecimal.valueOf(10000));

      // Act
      Payments result = useCase.execute(ticket, price, checkOut);

      // Assert
      assertThat(result).isEqualTo(existingPayment);
      verify(paymentsRepository, never()).processPayment(any());
    }

    @Test
    @DisplayName("Should ignore stranded pending payment and process replacement effective payment")
    void shouldIgnorePendingPaymentAndProcessReplacementEffectivePayment() {
      // Arrange
      UUID ticketId = UUID.randomUUID();
      BigDecimal amount = BigDecimal.valueOf(10000);
      ParkingTickets ticket = ParkingTickets.builder().id(ticketId).build();
      Payments pendingPayment = Payments.builder()
        .id(UUID.randomUUID())
        .parkingTicket(ticket)
        .amount(amount)
        .paymentMethod(PaymentsMethods.PAY_LINK)
        .status(PaymentStatus.PENDING_PAYMENT)
        .build();
      Payments replacementPayment = Payments.builder()
        .id(UUID.randomUUID())
        .parkingTicket(ticket)
        .amount(amount)
        .paymentMethod(PaymentsMethods.EFFECTIVE)
        .status(PaymentStatus.PAID)
        .build();

      when(paymentsRepository.findByParkingTicketId(ticketId)).thenReturn(Optional.of(pendingPayment));
      when(paymentsRepository.processPayment(any(Payments.class))).thenReturn(Result.success(replacementPayment));

      CheckOut checkOut = new NoSendCheckOut(ticketId, UUID.randomUUID(), PaymentsMethods.EFFECTIVE);
      PriceDetailed price = createSamplePriceDetailed(amount);

      // Act
      Payments result = useCase.execute(ticket, price, checkOut);

      // Assert
      assertThat(result).isEqualTo(replacementPayment);
      assertThat(result.getStatus()).isEqualTo(PaymentStatus.PAID);
      verify(paymentsRepository).processPayment(any(Payments.class));
      verify(parkingTicketsRepository).closeTicket(ticketId);
    }
  }

  @Nested
  @DisplayName("New Payment Intent")
  class NewPaymentIntentTests {

    @Test
    @DisplayName("Should process effective cash payment when no existing payment found")
    void shouldProcessEffectivePaymentWhenNoneExists() {
      // Arrange
      UUID ticketId = UUID.randomUUID();
      ParkingTickets ticket = ParkingTickets.builder().id(ticketId).build();
      BigDecimal amount = BigDecimal.valueOf(12000);
      PriceDetailed price = createSamplePriceDetailed(amount);
      CheckOut checkOut = new NoSendCheckOut(ticketId, UUID.randomUUID(), PaymentsMethods.EFFECTIVE);

      Payments processedPayment = Payments.builder()
        .id(UUID.randomUUID())
        .parkingTicket(ticket)
        .amount(amount)
        .paymentMethod(PaymentsMethods.EFFECTIVE)
        .status(PaymentStatus.PAID)
        .build();

      when(paymentsRepository.findByParkingTicketId(ticketId)).thenReturn(Optional.empty());
      when(paymentsRepository.processPayment(any(Payments.class))).thenReturn(Result.success(processedPayment));

      // Act
      Payments result = useCase.execute(ticket, price, checkOut);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getStatus()).isEqualTo(PaymentStatus.PAID);
      verify(parkingTicketsRepository).closeTicket(ticketId);
    }

    @Test
    @DisplayName("Should throw ProcessPaymentException when payment processing fails")
    void shouldThrowWhenPaymentFails() {
      // Arrange
      UUID ticketId = UUID.randomUUID();
      ParkingTickets ticket = ParkingTickets.builder().id(ticketId).build();
      PriceDetailed price = createSamplePriceDetailed(BigDecimal.TEN);
      CheckOut checkOut = new NoSendCheckOut(ticketId, UUID.randomUUID(), PaymentsMethods.EFFECTIVE);

      when(paymentsRepository.findByParkingTicketId(ticketId)).thenReturn(Optional.empty());
      when(paymentsRepository.processPayment(any(Payments.class)))
        .thenReturn(Result.failure(new PaymentError.DatabaseError("Failure in DB")));

      // Act & Assert
      assertThatThrownBy(() -> useCase.execute(ticket, price, checkOut))
        .isInstanceOf(ProcessPaymentException.class);
    }

    @Test
    @DisplayName("Should reject PAY_LINK immediately when payment provider gateway is disabled")
    void shouldRejectPayLinkWhenProviderIsDisabled() {
      // Arrange
      UUID ticketId = UUID.randomUUID();
      ParkingTickets ticket = ParkingTickets.builder().id(ticketId).build();
      PriceDetailed price = createSamplePriceDetailed(BigDecimal.valueOf(15000));
      CheckOut checkOut = new NoSendCheckOut(ticketId, UUID.randomUUID(), PaymentsMethods.PAY_LINK);

      when(paymentsRepository.findByParkingTicketId(ticketId)).thenReturn(Optional.empty());
      when(paymentProviderGateway.isEnabled()).thenReturn(false);

      // Act & Assert
      assertThatThrownBy(() -> useCase.execute(ticket, price, checkOut))
        .isInstanceOf(ProcessPaymentException.class)
        .hasMessage("Payment module is disabled in this environment");

      verify(paymentsRepository, never()).processPayment(any(Payments.class));
      verify(paymentProviderGateway, never()).processPayment(any(), any(), any());
    }

    @Test
    @DisplayName("Should process PAY_LINK when payment provider gateway is enabled")
    void shouldProcessPayLinkWhenProviderIsEnabled() {
      // Arrange
      UUID ticketId = UUID.randomUUID();
      BigDecimal amount = BigDecimal.valueOf(15000);
      ParkingTickets ticket = ParkingTickets.builder().id(ticketId).build();
      PriceDetailed price = createSamplePriceDetailed(amount);
      CheckOut checkOut = new NoSendCheckOut(ticketId, UUID.randomUUID(), PaymentsMethods.PAY_LINK);

      Payments initialPayment = Payments.builder()
        .id(UUID.randomUUID())
        .parkingTicket(ticket)
        .amount(amount)
        .paymentMethod(PaymentsMethods.PAY_LINK)
        .status(PaymentStatus.PENDING_CHECKOUT)
        .build();
      ProviderMetadata metadata = new ProviderMetadata("provider", "ext-1", "sess-1", "https://pay.test/1",
        OffsetDateTime.now().plusHours(1), "raw");
      Payments updatedPayment = initialPayment.toBuilder()
        .status(PaymentStatus.PENDING_PAYMENT)
        .checkoutSessionId("sess-1")
        .checkoutUrl("https://pay.test/1")
        .build();

      when(paymentsRepository.findByParkingTicketId(ticketId)).thenReturn(Optional.empty());
      when(paymentProviderGateway.isEnabled()).thenReturn(true);
      when(parkingTicketsRepository.findById(ticketId)).thenReturn(Optional.of(ticket));
      when(paymentsRepository.processPayment(any(Payments.class)))
        .thenReturn(Result.success(initialPayment))
        .thenReturn(Result.success(updatedPayment));
      when(paymentProviderGateway.processPayment(any(), any(), any())).thenReturn(Result.success(metadata));

      // Act
      Payments result = useCase.execute(ticket, price, checkOut);

      // Assert
      assertThat(result).isEqualTo(updatedPayment);
      assertThat(result.getStatus()).isEqualTo(PaymentStatus.PENDING_PAYMENT);
      verify(paymentProviderGateway).processPayment(eq(ticket), argThat(a -> a.compareTo(amount) == 0), eq(checkOut));
    }
  }
}
