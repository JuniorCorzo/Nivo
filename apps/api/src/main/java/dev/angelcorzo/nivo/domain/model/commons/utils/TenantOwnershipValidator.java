package dev.angelcorzo.nivo.domain.model.commons.utils;

import dev.angelcorzo.nivo.domain.model.tenants.valueobject.TenantReference;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Utility class for enforcing multi-tenant ownership boundaries on domain resources.
 *
 * <p>
 * Validates that a resource belonging to a tenant can only be accessed or mutated by an authenticated actor within that
 * same tenant, throwing a resource-specific not-found exception to prevent cross-tenant existence leakage.
 */
public final class TenantOwnershipValidator {

  private TenantOwnershipValidator() {
  }

  /**
   * Verifies that {@code resourceTenant} matches {@code currentTenantId} when both are present.
   *
   * @param currentTenantId
   *          the authenticated tenant identifier from the current context, may be {@code null}
   * @param resourceTenant
   *          the tenant reference attached to the target domain entity, may be {@code null}
   * @param notFoundExceptionSupplier
   *          supplies the exception to throw on tenant mismatch
   * @param <E>
   *          type of runtime exception thrown when ownership validation fails
   * @throws E
   *           if both tenant identifiers are non-null and do not match
   */
  public static <E extends RuntimeException> void validate(
    final UUID currentTenantId,
    final TenantReference resourceTenant,
    final Supplier<E> notFoundExceptionSupplier) {
    if (currentTenantId != null && resourceTenant != null && !currentTenantId.equals(resourceTenant.id())) {
      throw notFoundExceptionSupplier.get();
    }
  }
}
