package dev.angelcorzo.nivo.domain.usecase.policy;

import dev.angelcorzo.nivo.domain.model.specialpolicies.SpecialPolicies;
import dev.angelcorzo.nivo.domain.model.specialpolicies.gateways.SpecialPoliciesRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Lists all {@link SpecialPolicies} configured for a specific tenant.
 */
@RequiredArgsConstructor
public class ShowSpecialPoliciesByTenantUseCase {
  private final SpecialPoliciesRepository specialPoliciesRepository;

  /**
   * Retrieves all special pricing policies belonging to {@code tenantId}.
   *
   * @param tenantId
   *          tenant identifier enforcing multi-tenant isolation
   * @return tenant special policies
   */
  public List<SpecialPolicies> execute(UUID tenantId) {
    return this.specialPoliciesRepository.findAllByTenantId(tenantId);
  }
}
