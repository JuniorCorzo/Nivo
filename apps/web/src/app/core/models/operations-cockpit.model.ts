import type { VehicleType } from "./rate.model";

/** Real-time slot occupancy and availability metrics for the operations cockpit header. */
export interface OperationsKpiMetrics {
  availableCarSlotsCount: number;
  availableMotoSlotsCount: number;
  availableSlotsCount: number;
  occupationBarPercentage: number;
  occupationPercentage: number;
  occupiedSlotsCount: number;
  totalCarSlotsCount: number;
  totalMotoSlotsCount: number;
  totalSlotsCount: number;
}

/** Reactive view state driving the express check-in/check-out omnibar. */
export interface OperationsOmnibarState {
  availableCarSlotsCount: number;
  availableMotoSlotsCount: number;
  expressPlate: string;
  expressVehicleType: VehicleType;
  hasMultipleVehicleTypes: boolean;
  isSubmittingExpressCheckIn: boolean;
  searchTicketQuery: string;
}

/** Discriminated union of user actions emitted by the operations omnibar. */
export type OperationsOmnibarAction =
  | { type: "openQrScanner" }
  | { type: "openUnplatedCheckIn" }
  | { plate: string; type: "updatePlate" }
  | { query: string; type: "updateSearchQuery" }
  | { type: "selectVehicleType"; vehicleType: VehicleType }
  | { type: "submitCheckIn" }
  | { type: "submitCheckOut" };

/** Active status and vehicle-type filters applied to the operations slot grid. */
export interface OperationsSlotsGridFilters {
  statusFilter: string;
  vehicleFilter: string;
}

/** Filter mutation actions dispatched from the operations slot grid toolbar. */
export type OperationsSlotsFilterAction =
  | { type: "reset" }
  | { type: "status"; value: string }
  | { type: "vehicle"; value: string };

/** Selectable filter chip descriptor for operations status or vehicle filters. */
export interface OperationsFilterOption {
  activeClass: string;
  label: string;
  value: string;
}

/** Presentation model for a vehicle-type occupancy KPI card. */
export interface OperationsKpiVehicleCard {
  available: number;
  barClass: string;
  icon: string;
  iconBoxClass: string;
  id: string;
  label: string;
  occupiedPct: number;
  total: number;
}

/** Toggle button option for selecting a vehicle type during express check-in. */
export interface OperationsVehicleToggleOption {
  availableCount: number;
  icon: string;
  label: string;
  type: VehicleType;
}
