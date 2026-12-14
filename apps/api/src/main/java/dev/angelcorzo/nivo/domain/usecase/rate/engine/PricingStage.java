package dev.angelcorzo.nivo.domain.usecase.rate.engine;

/**
 * Functional contract for a single stage in the {@link PricingEngine} pipeline.
 *
 * <p>
 * Implementations receive an immutable {@link PricingContext} and return an updated context, typically honoring
 * {@link PricingContext#settled()} to short-circuit when an earlier stage finalized the charge.
 */
@FunctionalInterface
public interface PricingStage {
  /**
   * Applies this pricing rule to the current pipeline context.
   *
   * @param context
   *          current immutable pricing context
   * @return updated pricing context
   */
  PricingContext apply(PricingContext context);
}
