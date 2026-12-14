/** Minimal parking lot option displayed in dashboard scope selectors. */
export interface ParkingItem {
  id: string;
  name: string;
}

/** Active dashboard aggregation scope (`GLOBAL` across all lots or `SINGLE` parking lot). */
export interface ScopeState {
  mode: "GLOBAL" | "SINGLE";
  parkingId?: string;
}

/** Aggregated KPI summary rendered on the analytics dashboard. */
export interface DashboardSummaryModel {
  scope: string;
  parkingId?: string;
  totalCapacity: number;
  occupiedSlots: number;
  availableSlots: number;
  occupancyRate: number;
  todayRevenue: number;
  currency: string;
  avgStayMinutes: number;
  totalTickets: number;
  activeTickets: number;
  completedTickets: number;
  revenueDeltaPercentage?: number;
  avgStayDeltaMinutes?: number;
  digitalPaymentRatio?: number;
  gracePeriodMinutes?: number;
}

/** Single hourly bucket of check-ins, check-outs, and estimated occupancy rate. */
export interface HourlyOccupancyPointModel {
  hourBucket: string;
  checkins: number;
  checkouts: number;
  totalCapacity: number;
  estimatedOccupancyRate: number;
}

/** Per-parking lot metrics row used in multi-lot comparison views. */
export interface ParkingComparisonItemModel {
  parkingId: string;
  parkingName: string;
  totalSlots: number;
  occupiedSlots: number;
  occupancyRate: number;
  todayRevenue: number;
  activeTickets: number;
  avgStayMinutes: number;
}

/** Ticket-level operational report entry combining stay duration and payment details. */
export interface OperationalReportItemModel {
  ticketId: string;
  licensePlate: string;
  slotNumber: string;
  slotType: string;
  parkingName?: string;
  entryTime: string;
  exitTime?: string;
  durationMinutes?: number;
  ticketStatus: string;
  totalToCharge?: number;
  paymentStatus?: string;
  paymentMethod?: string;
  paidAmount?: number;
}

/** Paginated slice of {@link OperationalReportItemModel} records. */
export interface PaginatedOperationalReportModel {
  items: OperationalReportItemModel[];
  page: number;
  totalPages: number;
  totalElements: number;
}

/* Domain type aliases for backward-compatibility */
export type DashboardSummary = DashboardSummaryModel;
export type HourlyOccupancyPoint = HourlyOccupancyPointModel;
export type ParkingComparisonItem = ParkingComparisonItemModel;
export type OperationalReportItem = OperationalReportItemModel;
