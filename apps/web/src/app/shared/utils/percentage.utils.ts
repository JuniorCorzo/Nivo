/** Converts a decimal tax/rate fraction (e.g., `0.19`) into a percentage number (`19`). */
export const rateToPercentage = (rate?: number | null): number => {
  if (
    rate === null ||
    rate === undefined ||
    !Number.isFinite(rate) ||
    rate <= 0
  ) {
    return 0;
  }
  return Math.round(rate * 100 * 10_000) / 10_000;
};

/** Converts a percentage number (e.g., `19`) into a decimal fraction (`0.19`). */
export const percentageToRate = (percentage?: number | null): number => {
  if (
    percentage === null ||
    percentage === undefined ||
    !Number.isFinite(percentage) ||
    percentage <= 0
  ) {
    return 0;
  }
  return Math.round((percentage / 100) * 10_000) / 10_000;
};

/** Formats an IVA rate (decimal `0.19` or percentage `19`) as a localized percent string, or `"-"` if invalid. */
export const formatIvaRate = (
  rate?: number | null,
  locale = "es-CO"
): string => {
  if (
    rate === null ||
    rate === undefined ||
    !Number.isFinite(rate) ||
    rate < 0
  ) {
    return "-";
  }

  const normalizedRate = rate > 1 ? rate / 100 : rate;
  return new Intl.NumberFormat(locale, {
    maximumFractionDigits: 2,
    style: "percent",
  }).format(normalizedRate);
};

/** Namespace wrapper exposing percentage/rate conversion and IVA formatting helpers. */
export const PercentageConverter = {
  formatIvaRate,
  percentageToRate,
  rateToPercentage,
} as const;
