const parkingLotsSegment = "parking-lots";
const slotsSegment = "slots";
const ratesSegment = "rates";
const operationsSegment = "operations";
const ticketsSegment = "tickets";

/** Relative route path templates used when configuring Angular router definitions. */
export const APP_ROUTE_PATHS = {
  app: {
    createParkingLotRate: `${parkingLotsSegment}/:parkingId/${ratesSegment}/new`,
    createParkingLotSlot: `${parkingLotsSegment}/:parkingId/${slotsSegment}/new`,
    createParkingLots: `${parkingLotsSegment}/create`,
    dashboard: "dashboard",
    editParkingLotRate: `${parkingLotsSegment}/:parkingId/${ratesSegment}/:rateId/edit`,
    editParkingLotSlot: `${parkingLotsSegment}/:parkingId/${slotsSegment}/:slotId/edit`,
    editParkingLots: `${parkingLotsSegment}/:parkingId/edit`,
    parkingLotOperations: `${parkingLotsSegment}/:parkingId/${operationsSegment}`,
    parkingLotRates: `${parkingLotsSegment}/:parkingId/${ratesSegment}`,
    parkingLotSlotDetail: `${parkingLotsSegment}/:parkingId/${slotsSegment}/:slotId`,
    parkingLotSlots: `${parkingLotsSegment}/:parkingId/${slotsSegment}`,
    parkingLotTickets: `${parkingLotsSegment}/:parkingId/${ticketsSegment}`,
    parkingLots: parkingLotsSegment,
    tickets: ticketsSegment,
    users: "users",
  },
  auth: {
    login: "login",
    register: "register",
  },
  legal: {
    privacyPolicy: "privacidad",
    root: "legal",
  },
  privacy: {
    deletionRequest: "deletion-request",
    root: "privacy",
  },
} as const;

const parkingLotsRoute = `/app/${parkingLotsSegment}`;
/** Absolute route URLs and parameterized URL builders used for navigation links and guards. */
export const APP_ROUTES = {
  app: {
    createParkingLotRate: (parkingId: string) =>
      `${parkingLotsRoute}/${parkingId}/${ratesSegment}/new`,
    createParkingLotSlot: (parkingId: string) =>
      `${parkingLotsRoute}/${parkingId}/${slotsSegment}/new`,
    createParkingLots: `${parkingLotsRoute}/create`,
    dashboard: "/app/dashboard",
    editParkingLotRate: (parkingId: string, rateId: string) =>
      `${parkingLotsRoute}/${parkingId}/${ratesSegment}/${rateId}/edit`,
    editParkingLotSlot: (parkingId: string, slotId: string) =>
      `${parkingLotsRoute}/${parkingId}/${slotsSegment}/${slotId}/edit`,
    editParkingLots: (parkingId: string) =>
      `${parkingLotsRoute}/${parkingId}/edit`,
    parkingLotOperations: (parkingId: string) =>
      `${parkingLotsRoute}/${parkingId}/${operationsSegment}`,
    parkingLotRates: (parkingId: string) =>
      `${parkingLotsRoute}/${parkingId}/${ratesSegment}`,
    parkingLotSlotDetail: (parkingId: string, slotId: string) =>
      `${parkingLotsRoute}/${parkingId}/${slotsSegment}/${slotId}`,
    parkingLotSlots: (parkingId: string) =>
      `${parkingLotsRoute}/${parkingId}/${slotsSegment}`,
    parkingLotTickets: (parkingId: string) =>
      `${parkingLotsRoute}/${parkingId}/${ticketsSegment}`,
    parkingLots: parkingLotsRoute,
    tickets: `/app/${ticketsSegment}`,
    users: "/app/users",
  },
  auth: {
    login: "/auth/login",
    register: "/auth/register",
  },
  legal: {
    privacyPolicy: "/legal/privacidad",
  },
  privacy: {
    deletionRequest: "/privacy/deletion-request",
  },
} as const;
