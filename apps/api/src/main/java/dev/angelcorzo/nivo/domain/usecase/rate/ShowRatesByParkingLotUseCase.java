package dev.angelcorzo.nivo.domain.usecase.rate;

import dev.angelcorzo.nivo.domain.model.rates.Rates;
import dev.angelcorzo.nivo.domain.model.rates.gateways.RatesRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Lists all tariff rates configured for a given parking lot.
 */
@RequiredArgsConstructor
public class ShowRatesByParkingLotUseCase {
  private final RatesRepository ratesRepository;

  /**
   * Retrieves all tariff rates associated with {@code parkingLots}.
   *
   * @param parkingLots
   *          parking lot identifier
   * @return configured tariff rates
   */
  public List<Rates> execute(UUID parkingLots) {
    return this.ratesRepository.findAllByParkingLotId(parkingLots);
  }
}
