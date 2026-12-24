import { HttpClient, HttpParams } from "@angular/common/http";
import { inject, Injectable } from "@angular/core";
import { ApiConfiguration } from "@core/api/generated/api-configuration";
import type {
  ApiEnvelope,
  PublicDataDeletionStatus,
  SubmitDataDeletionPayload,
  SubmitDataDeletionResponse,
} from "@core/models/data-deletion-request.model";
import type { Observable } from "rxjs";
import { map } from "rxjs";

/**
 * Public (unauthenticated) client for submitting, verifying, and tracking ARCO data deletion requests.
 */
@Injectable({
  providedIn: "root",
})
export class DataDeletionRequestService {
  private readonly http = inject(HttpClient);
  private readonly apiConfig = inject(ApiConfiguration);

  private get baseUrl(): string {
    return `${this.apiConfig.rootUrl}/public/privacy/deletion-requests`;
  }

  /** Submits a new ARCO data deletion request. */
  submitRequest(
    payload: SubmitDataDeletionPayload
  ): Observable<SubmitDataDeletionResponse> {
    return this.http
      .post<ApiEnvelope<SubmitDataDeletionResponse>>(this.baseUrl, payload)
      .pipe(map((response) => response.data));
  }

  /** Verifies a deletion request using the raw verification token from the URL. */
  verifyRequest(token: string): Observable<PublicDataDeletionStatus> {
    return this.http
      .post<ApiEnvelope<PublicDataDeletionStatus>>(`${this.baseUrl}/verify`, {
        token,
      })
      .pipe(map((response) => response.data));
  }

  /** Retrieves public status by matching both tracking code and requester email. */
  getStatus(
    trackingCode: string,
    email: string
  ): Observable<PublicDataDeletionStatus> {
    const params = new HttpParams()
      .set("trackingCode", trackingCode)
      .set("email", email);
    return this.http
      .get<ApiEnvelope<PublicDataDeletionStatus>>(`${this.baseUrl}/status`, {
        params,
      })
      .pipe(map((response) => response.data));
  }
}
