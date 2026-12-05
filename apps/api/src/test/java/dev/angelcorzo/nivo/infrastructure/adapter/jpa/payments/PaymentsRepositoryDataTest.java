package dev.angelcorzo.nivo.infrastructure.adapter.jpa.payments;

import static org.assertj.core.api.Assertions.assertThat;

import dev.angelcorzo.nivo.domain.model.payments.enums.PaymentStatus;
import dev.angelcorzo.nivo.infrastructure.adapter.jpa.config.AbstractPostgresIntegrationTest;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackages = "dev.angelcorzo.nivo.infrastructure.adapter.jpa")
@EnableJpaRepositories(basePackageClasses = PaymentsRepositoryData.class)
@DisplayName("PaymentsRepositoryData JPA Query Tests (PostgreSQL Testcontainers)")
class PaymentsRepositoryDataTest extends AbstractPostgresIntegrationTest {

  @Autowired
  private EntityManager entityManager;

  @Autowired
  private PaymentsRepositoryData repository;

  private UUID tenantId;
  private UUID slotId;
  private UUID rateId;

  @BeforeEach
  void setUp() {
    tenantId = UUID.randomUUID();
    final UUID ownerId = UUID.randomUUID();
    final UUID parkingId = UUID.randomUUID();
    slotId = UUID.randomUUID();
    rateId = UUID.randomUUID();

    entityManager
      .createNativeQuery(
        "INSERT INTO nivo.tenants (id, company_name, created_at) VALUES (?, 'Tenant Test', CURRENT_TIMESTAMP)")
      .setParameter(1, tenantId)
      .executeUpdate();
    entityManager
      .createNativeQuery(
        "INSERT INTO nivo.users (id, full_name, email, password, role, tenant_id, created_at) VALUES (?, 'Owner', 'owner@pay.test', 'pwd', 'OWNER', ?, CURRENT_TIMESTAMP)")
      .setParameter(1, ownerId)
      .setParameter(2, tenantId)
      .executeUpdate();
    entityManager
      .createNativeQuery(
        "INSERT INTO nivo.parking_lots (id, tenant_id, owner_id, name, location_address, currency, created_at) VALUES (?, ?, ?, 'Lot 1', ROW('Calle 1', 'Bogota', 'Cundinamarca', 'CO', '110111')::nivo.address_t, 'COP', CURRENT_TIMESTAMP)")
      .setParameter(1, parkingId)
      .setParameter(2, tenantId)
      .setParameter(3, ownerId)
      .executeUpdate();
    entityManager
      .createNativeQuery(
        "INSERT INTO nivo.slots (id, parking_lot_id, tenant_id, slot_number, status, type, created_at) VALUES (?, ?, ?, 'A-01', 'OCCUPIED', 'CAR', CURRENT_TIMESTAMP)")
      .setParameter(1, slotId)
      .setParameter(2, parkingId)
      .setParameter(3, tenantId)
      .executeUpdate();
    entityManager
      .createNativeQuery(
        "INSERT INTO nivo.rates (id, parking_lot_id, tenant_id, name, description, price_per_unit, time_unit, vehicle_type, created_at) VALUES (?, ?, ?, 'Car Rate', 'Hourly', 5000.00, 'HOURS', 'CAR', CURRENT_TIMESTAMP)")
      .setParameter(1, rateId)
      .setParameter(2, parkingId)
      .setParameter(3, tenantId)
      .executeUpdate();
  }

  private UUID insertTicket(final String plate) {
    final UUID ticketId = UUID.randomUUID();
    entityManager
      .createNativeQuery(
        "INSERT INTO nivo.parking_tickets (id, tenant_id, slot_id, rate_id, license_plate, entry_time, status, total_to_charge, created_at) VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, 'OPEN', 0, CURRENT_TIMESTAMP)")
      .setParameter(1, ticketId)
      .setParameter(2, tenantId)
      .setParameter(3, slotId)
      .setParameter(4, rateId)
      .setParameter(5, plate)
      .executeUpdate();
    return ticketId;
  }

  private void insertPayment(final UUID ticketId, final String method, final String status) {
    entityManager
      .createNativeQuery(
        "INSERT INTO nivo.payments (id, tenant_id, parking_ticket_id, amount, payment_method, status, created_at) VALUES (?, ?, ?, 15000.00, ?, ?, CURRENT_TIMESTAMP)")
      .setParameter(1, UUID.randomUUID())
      .setParameter(2, tenantId)
      .setParameter(3, ticketId)
      .setParameter(4, method)
      .setParameter(5, status)
      .executeUpdate();
  }

  @Test
  @DisplayName("findByParkingTicketId should ignore PENDING_PAYMENT and PENDING_CHECKOUT rows")
  void shouldIgnorePendingCheckoutAndPendingPaymentRows() {
    final UUID pendingPaymentTicketId = insertTicket("PND-001");
    insertPayment(pendingPaymentTicketId, "PAY_LINK", "PENDING_PAYMENT");

    final UUID pendingCheckoutTicketId = insertTicket("PND-002");
    insertPayment(pendingCheckoutTicketId, "PAY_LINK", "PENDING_CHECKOUT");

    entityManager.flush();
    entityManager.clear();

    assertThat(repository.findByParkingTicketId(pendingPaymentTicketId)).isEmpty();
    assertThat(repository.findByParkingTicketId(pendingCheckoutTicketId)).isEmpty();
  }

  @Test
  @DisplayName("findByParkingTicketId should return PAID payment for ticket")
  void shouldReturnPaidPaymentForTicket() {
    final UUID paidTicketId = insertTicket("PAD-001");
    insertPayment(paidTicketId, "EFFECTIVE", "PAID");

    entityManager.flush();
    entityManager.clear();

    final Optional<PaymentsData> result = repository.findByParkingTicketId(paidTicketId);
    assertThat(result).isPresent();
    assertThat(result.get().getStatus()).isEqualTo(PaymentStatus.PAID);
    assertThat(result.get().getAmount()).isEqualByComparingTo(new BigDecimal("15000.00"));
  }
}
