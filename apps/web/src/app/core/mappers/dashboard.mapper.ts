import type {
  DashboardSummaryDto,
  HourlyOccupancyDto,
  OperationalReportDto,
  PageOperationalReportDto,
  ParkingComparisonDto,
} from "@core/api/generated/models";
import type {
  DashboardSummaryModel,
  HourlyOccupancyPointModel,
  OperationalReportItemModel,
  PaginatedOperationalReportModel,
  ParkingComparisonItemModel,
} from "@core/models/dashboard.model";

/** Runtime type guard verifying whether an unknown payload conforms to `DashboardSummaryDto`. */
export const isDashboardSummaryDto = (
  val?: unknown
): val is DashboardSummaryDto => {
  if (!val || typeof val !== "object" || Array.isArray(val)) {
    return false;
  }
  /* SAFETY: val is verified to be a non-null, non-array object matching partial DTO */
  const candidate = val as Partial<DashboardSummaryDto>;
  return (
    typeof candidate.scope === "string" &&
    typeof candidate.totalCapacity === "number" &&
    typeof candidate.occupiedSlots === "number" &&
    typeof candidate.availableSlots === "number" &&
    typeof candidate.occupancyRate === "number" &&
    typeof candidate.todayRevenue === "number" &&
    typeof candidate.currency === "string" &&
    typeof candidate.avgStayMinutes === "number" &&
    typeof candidate.totalTickets === "number" &&
    typeof candidate.activeTickets === "number" &&
    typeof candidate.completedTickets === "number"
  );
};

/** Maps a partial dashboard summary DTO into a normalized {@link DashboardSummaryModel} with safe defaults. */
export const mapToDashboardSummaryModel = (
  dto: Partial<DashboardSummaryDto>
): DashboardSummaryModel => ({
  activeTickets: dto.activeTickets ?? 0,
  availableSlots: dto.availableSlots ?? 0,
  avgStayDeltaMinutes: dto.avgStayDeltaMinutes ?? undefined,
  avgStayMinutes: dto.avgStayMinutes ?? 0,
  completedTickets: dto.completedTickets ?? 0,
  currency: dto.currency ?? "COP",
  digitalPaymentRatio: dto.digitalPaymentRatio ?? undefined,
  gracePeriodMinutes: dto.gracePeriodMinutes ?? undefined,
  occupancyRate: dto.occupancyRate ?? 0,
  occupiedSlots: dto.occupiedSlots ?? 0,
  parkingId: dto.parkingId ?? undefined,
  revenueDeltaPercentage: dto.revenueDeltaPercentage ?? undefined,
  scope: dto.scope ?? "GLOBAL",
  todayRevenue: dto.todayRevenue ?? 0,
  totalCapacity: dto.totalCapacity ?? 0,
  totalTickets: dto.totalTickets ?? 0,
});

/** Maps an hourly occupancy DTO into a chart-ready {@link HourlyOccupancyPointModel}. */
export const mapToHourlyOccupancyPoint = (
  dto: HourlyOccupancyDto
): HourlyOccupancyPointModel => ({
  checkins: dto.checkins ?? 0,
  checkouts: dto.checkouts ?? 0,
  estimatedOccupancyRate: dto.occupancyRate ?? 0,
  hourBucket: dto.hourBucket ?? "",
  totalCapacity: dto.totalCapacity ?? 0,
});

/** Maps a per-parking comparison DTO into a {@link ParkingComparisonItemModel}. */
export const mapToParkingComparisonItem = (
  dto: ParkingComparisonDto
): ParkingComparisonItemModel => ({
  activeTickets: dto.activeTickets ?? 0,
  avgStayMinutes: dto.avgStayMinutes ?? 0,
  occupancyRate: dto.occupancyRate ?? 0,
  occupiedSlots: dto.occupiedSlots ?? 0,
  parkingId: dto.parkingId ?? "",
  parkingName: dto.parkingName ?? "Sin nombre",
  todayRevenue: dto.todayRevenue ?? 0,
  totalSlots: dto.totalSlots ?? 0,
});

/** Maps a single operational report row DTO into an {@link OperationalReportItemModel}. */
export const mapToOperationalReportItem = (
  dto: OperationalReportDto
): OperationalReportItemModel => ({
  durationMinutes: dto.durationMinutes ?? undefined,
  entryTime: dto.entryTime ?? "",
  exitTime: dto.exitTime ?? undefined,
  licensePlate: dto.licensePlate ?? "---",
  paidAmount: dto.paidAmount ?? undefined,
  parkingName: dto.parkingName ?? undefined,
  paymentMethod: dto.paymentMethod ?? undefined,
  paymentStatus: dto.paymentStatus ?? undefined,
  slotNumber: dto.slotNumber ?? "---",
  slotType: dto.slotType ?? "CAR",
  ticketId: dto.ticketId ?? "",
  ticketStatus: dto.ticketStatus ?? "UNKNOWN",
  totalToCharge: dto.totalToCharge ?? undefined,
});

/** Maps a paged operational report DTO into a {@link PaginatedOperationalReportModel}. */
export const mapToPaginatedOperationalReport = (
  dto: PageOperationalReportDto
): PaginatedOperationalReportModel => ({
  items: (dto.content ?? []).map(mapToOperationalReportItem),
  page: dto.number ?? 0,
  totalElements: dto.totalElements ?? 0,
  totalPages: dto.totalPages ?? 1,
});
