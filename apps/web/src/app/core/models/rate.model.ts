/** Billing time unit for a parking rate. */
export type TimeUnit = "MINUTES" | "HOURS" | "DAYS";
/** Vehicle category eligible for a parking rate. */
export type VehicleType = "CAR" | "MOTORCYCLE" | "BIKE";
/** Mathematical operation applied by a special pricing policy. */
export type RatePolicyOperation = "SUBTRACT" | "PERCENTAGE" | "SET";
/** Billing attribute modified by a special pricing policy. */
export type RatePolicyTarget = "PRICE" | "TIME" | "DISCOUNT" | "SURCHARGE";

/** Special pricing modifier attached to a parking rate. */
export interface SpecialPolicyModel {
  id?: string;
  name: string;
  active: boolean;
  modifies: RatePolicyTarget;
  operation: RatePolicyOperation;
  valueToModify: number;
}

/** Parking rate configuration belonging to a parking lot. */
export interface RateModel {
  id: string;
  name: string;
  description: string;
  vehicleType: VehicleType;
  timeUnit: TimeUnit;
  pricePerUnit: number;
  minChargeTimeMinutes: number;
  parkingId: string;
  specialPolicy?: SpecialPolicyModel;
  createdAt: string;
  updatedAt: string;
}

/** Payload for creating a new parking rate. */
export interface CreateRateModel {
  parkingId: string;
  name: string;
  description?: string;
  vehicleType: VehicleType;
  timeUnit: TimeUnit;
  pricePerUnit: number;
  minChargeTimeMinutes: number;
  specialPolicyId?: string;
}

/** Payload for updating an existing parking rate. */
export interface UpdateRateModel {
  id: string;
  name?: string;
  description?: string;
  vehicleType?: VehicleType;
  timeUnit?: TimeUnit;
  pricePerUnit?: number;
  minChargeTimeMinutes?: number;
  specialPolicyId?: string;
}

/** Special policy parameters passed to the interactive rate simulator. */
export interface SimulateRateSpecialPolicyParams {
  name?: string;
  modifies: RatePolicyTarget;
  operation: RatePolicyOperation;
  valueToModify: number;
  active?: boolean;
}

/** Input parameters for simulating a parking stay price calculation. */
export interface SimulateRateParams {
  vehicleType: VehicleType;
  minutesStayed: number;
  pricePerUnit?: number;
  timeUnit?: TimeUnit;
  gracePeriodMinutes?: number;
  gracePeriodPrice?: number;
  minChargeTimeMinutes?: number;
  ivaRate?: number;
  rateName?: string;
  specialPolicy?: SimulateRateSpecialPolicyParams;
}

/** Single itemized line in a simulated rate breakdown. */
export interface SimulateRatePriceLine {
  concept: string;
  amount: number;
}

/** Detailed price simulation output including subtotal, tax, and itemized breakpoints. */
export interface SimulateRateResult {
  name: string;
  subtotal: number;
  ivaRate: number;
  ivaAmount: number;
  total: number;
  breakpoints: SimulateRatePriceLine[];
}
