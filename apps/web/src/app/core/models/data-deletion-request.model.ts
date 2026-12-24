export type DataDeletionRequestStatus =
  | "PENDING_VERIFICATION"
  | "VERIFIED"
  | "IN_REVIEW"
  | "COMPLETED"
  | "REJECTED";

export interface SubmitDataDeletionPayload {
  email: string;
  fullName?: string;
  licensePlate?: string;
  reason?: string;
}

export interface SubmitDataDeletionResponse {
  trackingCode: string;
  status: DataDeletionRequestStatus;
  createdAt: string;
}

export interface PublicDataDeletionStatus {
  trackingCode: string;
  status: DataDeletionRequestStatus;
  createdAt: string;
  verifiedAt?: string;
  resolvedAt?: string;
  updatedAt: string;
}

export interface ApiEnvelope<T> {
  status: string;
  data: T;
  message: string;
  timestamp: string;
}
