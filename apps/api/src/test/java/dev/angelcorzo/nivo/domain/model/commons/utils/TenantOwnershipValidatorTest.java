package dev.angelcorzo.nivo.domain.model.commons.utils;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.angelcorzo.nivo.domain.model.tenants.Tenants;
import dev.angelcorzo.nivo.domain.model.tenants.valueobject.TenantReference;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TenantOwnershipValidator Tests")
class TenantOwnershipValidatorTest {

  @Test
  @DisplayName("Should pass when currentTenantId matches resourceTenant")
  void shouldPassWhenTenantMatches() {
    UUID tenantId = UUID.randomUUID();
    TenantReference ref = TenantReference.of(Tenants.builder().id(tenantId).build());

    assertThatCode(() -> TenantOwnershipValidator.validate(tenantId, ref, () -> new RuntimeException("denied")))
      .doesNotThrowAnyException();
  }

  @Test
  @DisplayName("Should throw supplied exception when currentTenantId differs from resourceTenant")
  void shouldThrowWhenTenantMismatches() {
    UUID tenantA = UUID.randomUUID();
    UUID tenantB = UUID.randomUUID();
    TenantReference ref = TenantReference.of(Tenants.builder().id(tenantB).build());

    assertThatThrownBy(
      () -> TenantOwnershipValidator.validate(tenantA, ref, () -> new IllegalStateException("not found")))
      .isInstanceOf(IllegalStateException.class)
      .hasMessage("not found");
  }

  @Test
  @DisplayName("Should pass when currentTenantId or resourceTenant is null")
  void shouldPassWhenEitherIsNull() {
    UUID tenantId = UUID.randomUUID();
    TenantReference ref = TenantReference.of(Tenants.builder().id(tenantId).build());

    assertThatCode(() -> TenantOwnershipValidator.validate(null, ref, () -> new RuntimeException("denied")))
      .doesNotThrowAnyException();
    assertThatCode(() -> TenantOwnershipValidator.validate(tenantId, null, () -> new RuntimeException("denied")))
      .doesNotThrowAnyException();
  }
}
