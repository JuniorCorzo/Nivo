/** Formats a non-negative monetary amount with a leading `$` and localized thousands separators, or `"-"` when invalid. */
export const formatPrice = (
  price?: number | null,
  locale = "es-CO"
): string => {
  if (
    price === null ||
    price === undefined ||
    !Number.isFinite(price) ||
    price < 0
  ) {
    return "-";
  }

  return `$ ${new Intl.NumberFormat(locale).format(price)}`;
};

/** Namespace wrapper exposing price formatting helpers. */
export const PriceConverter = {
  formatPrice,
} as const;
