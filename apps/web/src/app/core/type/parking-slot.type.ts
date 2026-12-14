import type { SlotType } from "./slot-distribution.type";

/** Operational availability status of an individual parking slot. */
export type ParkingSlotStatus =
  | "AVAILABLE"
  | "OCCUPIED"
  | "MAINTENANCE"
  | "RESERVED";

/** Individual parking stall belonging to a parking lot zone. */
export interface ParkingSlot {
  id: string;
  parkingId: string;
  number: string;
  prefix: string;
  zone: string;
  type: SlotType;
  status: ParkingSlotStatus;
  hasTicket: boolean;
  hasHistory: boolean;
  plate?: string;
  createdAt: string;
  updatedAt: string;
}

/** Specification for bulk-creating a numbered range of parking slots within a zone. */
export interface ParkingSlotBatch {
  prefix: string;
  from: number;
  to: number;
  zone: string;
  type: SlotType;
  status: ParkingSlotStatus;
}
