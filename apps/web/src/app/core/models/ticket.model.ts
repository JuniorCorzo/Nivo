/** Lifecycle state of a parking ticket. */
export type TicketStatus = "OPEN" | "CLOSED" | "LOST" | "ANNULLED";
/** Primary payment settlement methods accepted by ticket checkout endpoints. */
export type TicketPaymentMethod = "EFFECTIVE" | "PAY_LINK";
/** Extended checkout payment options displayed in the cashier UI. */
export type CheckoutPaymentMethod = TicketPaymentMethod | "CARD" | "TRANSFER";
/** Delivery channel used to share a digital ticket receipt or payment link. */
export type TicketSendVia = "URL" | "EMAIL" | "SMS";
/** Supported license plate origin format or unplated vehicle mode. */
export type PlateCountry = "CO" | "VE" | "UNPLATED";

/** Single itemized pricing line returned by the checkout calculator. */
export interface PriceLineModel {
  concept: string;
  amount: number;
}

/** Detailed price calculation breakdown for a parking ticket stay. */
export interface PriceDetailedModel {
  name: string;
  subtotal: number;
  ivaRate: number;
  ivaAmount: number;
  total: number;
  breakdown: PriceLineModel[];
}

/** Payload submitted when checking in a vehicle to create an active parking ticket. */
export interface CreateTicketPayload {
  slotId: string;
  rateId: string;
  plate: string;
  email?: string;
  plateCountry?: PlateCountry;
  photoUrl?: string;
  phoneNumber?: string;
}

/** Payload submitted when checking out an active parking ticket. */
export interface CheckOutPayload {
  ticketId: string;
  sendVia?: TicketSendVia;
  paymentMethod?: TicketPaymentMethod;
  email?: string;
}

/** Normalized ticket view model used across operations, history, and checkout views. */
export interface TicketSummary {
  id: string;
  licensePlate: string;
  slotId?: string;
  slotNumber?: string;
  slotType?: string;
  rateId?: string;
  rateName?: string;
  parkingLotId?: string;
  parkingLotName?: string;
  entryTime: string;
  exitTime?: string;
  totalToCharge?: number;
  status: TicketStatus;
  barcode?: string;
  paymentMethod?: string;
  transactionReference?: string;
  plateCountry?: PlateCountry;
  photoUrl?: string;
  phoneNumber?: string;
  createdAt?: string;
  updatedAt?: string;
}

/** Confirmed or pending payment record associated with a ticket checkout. */
export interface PaymentRecord {
  id: string;
  amount: number;
  paymentMethod: string;
  paymentUrl?: string;
  status: string;
  ticket?: TicketSummary;
  createdAt?: string;
}
