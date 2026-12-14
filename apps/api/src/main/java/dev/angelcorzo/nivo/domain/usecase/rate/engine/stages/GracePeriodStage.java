package dev.angelcorzo.nivo.domain.usecase.rate.engine.stages;

import dev.angelcorzo.nivo.domain.model.parkinglots.ParkingLotPolicy;
import dev.angelcorzo.nivo.domain.usecase.rate.dtos.PriceLine;
import dev.angelcorzo.nivo.domain.usecase.rate.engine.PricingContext;
import dev.angelcorzo.nivo.domain.usecase.rate.engine.PricingStage;

/**
 * {@link PricingStage} evaluating the parking lot's grace-period policy before base rate calculation.
 *
 * <p>
 * When the stay falls within the configured grace window, settles the context immediately either at zero cost (free
 * grace period) or at the flat grace-period fee.
 */
public class GracePeriodStage implements PricingStage {

  @Override
  public PricingContext apply(PricingContext context) {
    if (context.settled()) {
      return context;
    }

    ParkingLotPolicy policy = context.policy();
    if (policy == null || policy.gracePeriod() == null || !policy.gracePeriod().covers(context.duration())) {
      return context;
    }

    if (policy.gracePeriod().isFree()) {
      return context.toSettled();
    }

    PriceLine line = PriceLine.of("Grace period", policy.gracePeriod().price());
    return context.withSubtotal(policy.gracePeriod().price(), line).toSettled();
  }
}
