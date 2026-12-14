/** Supported parking slot vehicle or accessibility categories. */
export type SlotType =
  | "CAR"
  | "MOTORCYCLE"
  | "BIKE"
  | "ELECTRIC_VEHICLE"
  | "DISABLED";

/** Group of parking slots sharing a prefix, zone, and {@link SlotType}. */
export interface SlotDistribution {
  prefix: string;
  zone: string;
  type: SlotType;
  count: number;
}
