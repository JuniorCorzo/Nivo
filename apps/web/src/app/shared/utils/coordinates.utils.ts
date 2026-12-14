import type { Coordinates } from "@core/type/coordinates.type";

const DEFAULT_FRACTION_DIGITS = 4;

/** Formats a single numeric latitude or longitude to 4 fixed decimal places, or `undefined` if invalid. */
export const formatCoordinate = (
  coordinate?: number | null,
  locale = "es-CO"
): string | undefined => {
  if (
    coordinate === null ||
    coordinate === undefined ||
    !Number.isFinite(coordinate)
  ) {
    return undefined;
  }

  return new Intl.NumberFormat(locale, {
    maximumFractionDigits: DEFAULT_FRACTION_DIGITS,
    minimumFractionDigits: DEFAULT_FRACTION_DIGITS,
  }).format(coordinate);
};

/** Formats a {@link Coordinates} pair into a display string separated by `separator`, or `""` when invalid. */
export const formatCoordinates = (
  coordinates?: Coordinates | null,
  separator = ", "
): string => {
  if (!coordinates) {
    return "";
  }

  const formattedLatitude = formatCoordinate(coordinates.latitude);
  const formattedLongitude = formatCoordinate(coordinates.longitude);

  if (formattedLatitude === undefined || formattedLongitude === undefined) {
    return "";
  }

  return `${formattedLatitude}${separator}${formattedLongitude}`;
};
