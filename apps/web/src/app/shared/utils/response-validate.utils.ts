import type { ResponseErrorModel } from "@core/models/response.model";

/** Unvalidated error object shape inspected by {@link isResponseError}. */
export interface RawErrorPayload {
  code?: unknown;
  error?: unknown;
  message?: unknown;
  status?: unknown;
}

/** Runtime type guard verifying whether a raw HTTP error payload conforms to {@link ResponseErrorModel}. */
export const isResponseError = (
  response: RawErrorPayload | null | undefined
): response is ResponseErrorModel =>
  Boolean(
    response &&
    typeof response === "object" &&
    "error" in response &&
    "status" in response &&
    "code" in response
  );
