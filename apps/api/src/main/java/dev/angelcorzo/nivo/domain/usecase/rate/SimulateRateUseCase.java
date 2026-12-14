package dev.angelcorzo.nivo.domain.usecase.rate;

import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLotPolicy;
import dev.angelcorzo.nivo.domain.model.rates.valueobject.RateReference;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceDetailed;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.SimulateRateCommand;
import dev.angelcorzo.nivo.domain.usecase.rate.engine.PricingContext;
import dev.angelcorzo.nivo.domain.usecase.rate.engine.PricingEngine;
import dev.angelcorzo.nivo.domain.usecase.rate.engine.StayInterval;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Executes a stateless parking fee simulation through {@link PricingEngine} without reading or persisting tickets.
 */
@RequiredArgsConstructor
public class SimulateRateUseCase {

  private final PricingEngine pricingEngine;
  private final Clock clock;

  /**
   * Simulates a parking stay of {@code command.minutesStayed()} ending at the current clock instant.
   *
   * @param command
   *          simulation inputs (rate parameters, policy overrides, and stay duration)
   * @return itemized simulated price breakdown
   * @throws NullPointerException
   *           if {@code command} is {@code null}
   */
  public PriceDetailed execute(final SimulateRateCommand command) {
    Objects.requireNonNull(command, "SimulateRateCommand cannot be null");
    final RateReference rate = command.toRateReference();
    final ParkingLotPolicy policy = command.toParkingLotPolicy();

    final OffsetDateTime now = OffsetDateTime.now(this.clock);
    final OffsetDateTime entryTime = now.minusMinutes(command.minutesStayed());
    final StayInterval stayInterval = StayInterval.of(entryTime, now);

    final PricingContext context = PricingContext.of(rate, policy, stayInterval);

    return this.pricingEngine.calculate(context, "Simulador Nivo");
  }
}
