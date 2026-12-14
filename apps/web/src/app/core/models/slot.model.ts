/** Operational status of a parking slot. */
export type SlotStatus = "AVAILABLE" | "OCCUPIED" | "RESERVED" | "MAINTENANCE";
/** Vehicle or accessibility category of a parking slot. */
export type SlotType =
  | "CAR"
  | "MOTORCYCLE"
  | "BIKE"
  | "ELECTRIC_VEHICLE"
  | "DISABLED";

/** Persisted parking slot entity. */
export interface Slot {
  id: string;
  slotNumber: string;
  status: SlotStatus;
  type: SlotType;
  parkingId: string;
  createdAt: string;
  updatedAt: string;
  hasCharger: boolean;
  isAccessible: boolean;
  isActive: boolean;
}

/** Alias for {@link Slot}. */
export type SlotModel = Slot;

/** Enriched parking slot summary including zone, prefix, and active ticket flags. */
export interface SlotSummary {
  id: string;
  parkingName: string;
  slotNumber: string;
  prefix: string;
  zone: string;
  type: SlotType;
  status: SlotStatus;
  hasHistory?: boolean;
  hasTicket?: boolean;
  hasCharger: boolean;
  isAccessible: boolean;
  isActive: boolean;
}

/** Payload for creating or updating an individual parking slot. */
export interface UpsertSlotModel {
  id?: string;
  parkingLotId: string;
  slotNumber: string;
  status: SlotStatus;
  type: SlotType;
}

/** Definition of a homogeneous slot group created in batch. */
export interface CreatedSlotGroup {
  prefix: string;
  zone: string;
  slotType: SlotType;
  numberSlots: number;
}

/** Payload for bulk-creating one or more slot groups in a parking lot. */
export interface BatchCreateSlotModel {
  parkingLotId: string;
  slots: CreatedSlotGroup[];
}

/** Payload for bulk-updating slot attributes such as EV charger or accessibility flags. */
export interface UpdateSlotMetadataPayload {
  slotIds: string[];
  hasCharger?: boolean;
  isAccessible?: boolean;
  isActive?: boolean;
}

/** Payload for renaming a slot group's zone or prefix across all matching slots. */
export interface UpdateSlotGroupPayload {
  parkingId: string;
  currentZone: string;
  currentPrefix: string;
  newZone?: string;
  newPrefix?: string;
}
