package dev.angelcorzo.nivo.domain.usecase.dashboard.strategy;

import dev.angelcorzo.nivo.domain.usecase.dashboard.DashboardSummaryQuery;
import dev.angelcorzo.nivo.domain.usecase.dashboard.dtos.DashboardSummaryDTO;

/**
 * Strategy contract for resolving {@link DashboardSummaryDTO} snapshots according to query scope (single parking lot vs
 * global tenant consolidation).
 */
public interface DashboardSummaryStrategy {

  /**
   * Returns {@code true} when this strategy handles the supplied query scope.
   *
   * @param query
   *          dashboard summary query parameters
   * @return whether this strategy applies
   */
  boolean supports(DashboardSummaryQuery query);

  /**
   * Computes the dashboard summary for a supported query.
   *
   * @param query
   *          dashboard summary query parameters
   * @return resolved dashboard summary
   */
  DashboardSummaryDTO execute(DashboardSummaryQuery query);
}
