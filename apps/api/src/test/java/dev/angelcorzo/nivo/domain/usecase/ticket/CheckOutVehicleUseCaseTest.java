package dev.angelcorzo.nivo.domain.usecase.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.parkingtickets.ParkingTickets;
import dev.angelcorzo.nivo.domain.model.tenants.Tenants;
import dev.angelcorzo.nivo.domain.model.tenants.valueobject.TenantReference;
import dev.angelcorzo.nivo.domain.model.parkingtickets.enums.ParkingTicketStatus;
import dev.angelcorzo.nivo.domain.model.parkingtickets.gateways.ParkingTicketsRepository;
import dev.angelcorzo.nivo.domain.model.payments.Payments;
import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentStatus;
import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentsMethods;
import dev.angelcorzo.nivo.domain.model.payments.exceptions.ProcessPaymentException;
import dev.angelcorzo.nivo.domain.model.payments.valueobject.check_out.CheckOut;
import dev.angelcorzo.nivo.domain.model.payments.valueobject.check_out.NoSendCheckOut;
import dev.angelcorzo.nivo.domain.usecase.payment.ProcessPaymentUseCase;
import dev.angelcorzo.nivo.domain.usecase.rate.CalculateRateUseCase;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceDetailed;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceLine;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("CheckOutVehicleUseCase Tests")
class CheckOutVehicleUseCaseTest {

  private ProcessPaymentUseCase processPayment;
  private CalculateRateUseCase calculateRateUseCase;
  private ParkingTicketsRepository parkingTicketsRepository;
  private AuthenticationContextGateway authenticationContext;
  private CheckOutVehicleUseCase useCase;

  @BeforeEach
  void setUp() {
    processPayment = mock(ProcessPaymentUseCase.class);
    calculateRateUseCase = mock(CalculateRateUseCase.class);
    parkingTicketsRepository = mock(ParkingTicketsRepository.class);
    authenticationContext = mock(AuthenticationContextGateway.class);

    useCase = new CheckOutVehicleUseCase(
      processPayment, calculateRateUseCase, parkingTicketsRepository, authenticationContext);
  }

  @Test
  @DisplayName("Should block checkout when authenticated tenant differs from ticket tenant even if command tenantId is null")
  void shouldBlockCrossTenantCheckoutFromAuthContext() {
    UUID ticketId = UUID.randomUUID();
    UUID tenantA = UUID.randomUUID();
    UUID tenantB = UUID.randomUUID();
    CheckOut command = new NoSendCheckOut(ticketId, null, PaymentsMethods.EFFECTIVE);
    ParkingTickets ticket = ParkingTickets.builder()
      .id(ticketId)
      .status(ParkingTicketStatus.OPEN)
      .tenant(TenantReference.of(Tenants.builder().id(tenantB).build()))
      .build();

    when(parkingTicketsRepository.findById(ticketId)).thenReturn(Optional.of(ticket));
    when(authenticationContext.getCurrentTenantId()).thenReturn(tenantA);

    assertThatThrownBy(() -> useCase.execute(command))
      .isInstanceOf(ProcessPaymentException.class);
    verifyNoInteractions(processPayment, calculateRateUseCase);
  }

  @Nested
  @DisplayName("Happy Path")
  class HappyPath {

    @Test
    @DisplayName("Should successfully checkout vehicle and process payment")
    void shouldCheckOutVehicleSuccessfully() {
      // Arrange
      UUID ticketId = UUID.randomUUID();
      UUID tenantId = UUID.randomUUID();
      CheckOut command = new NoSendCheckOut(ticketId, tenantId, PaymentsMethods.EFFECTIVE);

      ParkingTickets ticket = ParkingTickets.builder().id(ticketId).status(ParkingTicketStatus.OPEN).build();

      PriceDetailed price = PriceDetailed.of("Central Parking");
      price.addLine(new PriceLine("Base", BigDecimal.valueOf(10000)));
      price.setIvaRate(BigDecimal.valueOf(0.19));

      Payments payment = Payments.builder()
        .id(UUID.randomUUID())
        .status(PaymentStatus.PAID)
        .paymentMethod(PaymentsMethods.EFFECTIVE)
        .build();

      when(parkingTicketsRepository.findById(ticketId)).thenReturn(Optional.of(ticket));
      when(calculateRateUseCase.execute(ticketId)).thenReturn(price);
      when(processPayment.execute(ticket, price, command)).thenReturn(payment);

      // Act
      Payments result = useCase.execute(command);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getStatus()).isEqualTo(PaymentStatus.PAID);
      verify(calculateRateUseCase).execute(ticketId);
      verify(processPayment).execute(ticket, price, command);
    }
  }

  @Nested
  @DisplayName("Validation & Error Cases")
  class ErrorCases {

    @Test
    @DisplayName("Should throw ProcessPaymentException when ticket is not found")
    void shouldThrowWhenTicketNotFound() {
      UUID ticketId = UUID.randomUUID();
      UUID tenantId = UUID.randomUUID();
      CheckOut command = new NoSendCheckOut(ticketId, tenantId, PaymentsMethods.EFFECTIVE);

      when(parkingTicketsRepository.findById(ticketId)).thenReturn(Optional.empty());

      assertThatThrownBy(() -> useCase.execute(command)).isInstanceOf(ProcessPaymentException.class);
    }

    @Test
    @DisplayName("Should throw ProcessPaymentException with Duplicate error when ticket is already closed")
    void shouldThrowWhenTicketAlreadyClosed() {
      UUID ticketId = UUID.randomUUID();
      UUID tenantId = UUID.randomUUID();
      CheckOut command = new NoSendCheckOut(ticketId, tenantId, PaymentsMethods.EFFECTIVE);

      ParkingTickets ticket = ParkingTickets.builder().id(ticketId).status(ParkingTicketStatus.CLOSED).build();

      when(parkingTicketsRepository.findById(ticketId)).thenReturn(Optional.of(ticket));

      assertThatThrownBy(() -> useCase.execute(command)).isInstanceOf(ProcessPaymentException.class);
    }

    @Test
    @DisplayName("Should throw ProcessPaymentException when ticket status is LOST")
    void shouldThrowWhenTicketStatusIsLost() {
      UUID ticketId = UUID.randomUUID();
      UUID tenantId = UUID.randomUUID();
      CheckOut command = new NoSendCheckOut(ticketId, tenantId, PaymentsMethods.EFFECTIVE);

      ParkingTickets ticket = ParkingTickets.builder().id(ticketId).status(ParkingTicketStatus.LOST).build();

      when(parkingTicketsRepository.findById(ticketId)).thenReturn(Optional.of(ticket));

      assertThatThrownBy(() -> useCase.execute(command)).isInstanceOf(ProcessPaymentException.class);
    }

    @Test
    @DisplayName("Should throw ProcessPaymentException when ticket belongs to different tenant")
    void shouldThrowWhenTicketBelongsToDifferentTenant() {
      UUID ticketId = UUID.randomUUID();
      UUID tenantA = UUID.randomUUID();
      UUID tenantB = UUID.randomUUID();
      CheckOut command = new NoSendCheckOut(ticketId, tenantA, PaymentsMethods.EFFECTIVE);

      ParkingTickets ticket = ParkingTickets.builder()
        .id(ticketId)
        .status(ParkingTicketStatus.OPEN)
        .tenant(dev.angelcorzo.nivo.domain.model.tenants.valueobject.TenantReference.of(
          dev.angelcorzo.nivo.domain.model.tenants.Tenants.builder().id(tenantB).build()))
        .build();

      when(parkingTicketsRepository.findById(ticketId)).thenReturn(Optional.of(ticket));

      assertThatThrownBy(() -> useCase.execute(command)).isInstanceOf(ProcessPaymentException.class);
    }
  }
}
