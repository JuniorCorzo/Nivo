package dev.angelcorzo.nivo.domain.usecase.rate;

import dev.angelcorzo.nivo.domain.model.authentication.gateway.AuthenticationContextGateway;
import dev.angelcorzo.nivo.domain.model.rates.Rates;
import dev.angelcorzo.nivo.domain.model.rates.exceptions.RateInUseException;
import dev.angelcorzo.nivo.domain.model.rates.exceptions.RateNotFoundException;
import dev.angelcorzo.nivo.domain.model.rates.gateways.RatesRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Deletes a tenant-owned tariff rate after verifying multi-tenant ownership and ensuring no active tickets reference
 * it.
 */
@RequiredArgsConstructor
public class DeleteRateUseCase {
  private final RatesRepository ratesRepository;
  private final AuthenticationContextGateway authenticationContext;

  public void execute(final UUID id) {
    this.execute(id, this.authenticationContext.getCurrentTenantId());
  }

  /**
   * Deletes the rate identified by {@code id} if it belongs to {@code tenantId} and has no active tickets.
   *
   * @param id
   *          tariff rate identifier
   * @param tenantId
   *          expected owning tenant identifier
   * @throws RateNotFoundException
   *           if the rate does not exist or belongs to another tenant
   * @throws RateInUseException
   *           if the rate is referenced by active tickets
   */
  public void execute(final UUID id, final UUID tenantId) {
    final Rates rate = this.ratesRepository.findById(id).orElseThrow(() -> new RateNotFoundException(id));

    if (rate.getTenant() == null || !tenantId.equals(rate.getTenant().id())) {
      throw new RateNotFoundException(id);
    }

    if (this.ratesRepository.hasActiveTickets(id)) {
      throw new RateInUseException(id);
    }

    this.ratesRepository.deleteById(id);
  }
}
