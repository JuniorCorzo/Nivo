import { provideHttpClient } from "@angular/common/http";
import {
  HttpTestingController,
  provideHttpClientTesting,
} from "@angular/common/http/testing";
import { TestBed } from "@angular/core/testing";
import { ApiConfiguration } from "@core/api/generated/api-configuration";
import { firstValueFrom } from "rxjs";
import { afterEach, beforeEach, describe, expect, it } from "vitest";

import { DataDeletionRequestService } from "./data-deletion-request.service";

describe("DataDeletionRequestService", () => {
  let service: DataDeletionRequestService;
  let httpMock: HttpTestingController;
  const rootUrl = "http://localhost:8080/api";

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ApiConfiguration, useValue: { rootUrl } },
        DataDeletionRequestService,
      ],
    });

    service = TestBed.inject(DataDeletionRequestService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it("should submit a deletion request and unwrap the response envelope", async () => {
    const promise = firstValueFrom(
      service.submitRequest({
        email: "user@example.com",
        fullName: "Ana Perez",
        licensePlate: "ABC123",
        reason: "Eliminar mis datos",
      })
    );

    const req = httpMock.expectOne(
      `${rootUrl}/public/privacy/deletion-requests`
    );
    expect(req.request.method).toBe("POST");
    expect(req.request.body).toEqual({
      email: "user@example.com",
      fullName: "Ana Perez",
      licensePlate: "ABC123",
      reason: "Eliminar mis datos",
    });

    req.flush({
      data: {
        createdAt: "2026-12-24T12:00:00Z",
        status: "PENDING_VERIFICATION",
        trackingCode: "ARCO-1234ABCD",
      },
      message: "Data deletion request submitted",
      status: "201 CREATED",
      timestamp: "2026-12-24T12:00:00Z",
    });

    const result = await promise;
    expect(result).toEqual({
      createdAt: "2026-12-24T12:00:00Z",
      status: "PENDING_VERIFICATION",
      trackingCode: "ARCO-1234ABCD",
    });
  });

  it("should verify a deletion request token", async () => {
    const promise = firstValueFrom(service.verifyRequest("raw-token-123"));

    const req = httpMock.expectOne(
      `${rootUrl}/public/privacy/deletion-requests/verify`
    );
    expect(req.request.method).toBe("POST");
    expect(req.request.body).toEqual({ token: "raw-token-123" });

    req.flush({
      data: {
        createdAt: "2026-12-24T12:00:00Z",
        status: "VERIFIED",
        trackingCode: "ARCO-1234ABCD",
        updatedAt: "2026-12-24T12:05:00Z",
        verifiedAt: "2026-12-24T12:05:00Z",
      },
      message: "Verified",
      status: "200 OK",
      timestamp: "2026-12-24T12:05:00Z",
    });

    const result = await promise;
    expect(result.status).toBe("VERIFIED");
    expect(result.trackingCode).toBe("ARCO-1234ABCD");
  });

  it("should query deletion request status with trackingCode and email params", async () => {
    const promise = firstValueFrom(
      service.getStatus("ARCO-1234ABCD", "user@example.com")
    );

    const req = httpMock.expectOne(
      (r) =>
        r.url === `${rootUrl}/public/privacy/deletion-requests/status` &&
        r.params.get("trackingCode") === "ARCO-1234ABCD" &&
        r.params.get("email") === "user@example.com"
    );
    expect(req.request.method).toBe("GET");

    req.flush({
      data: {
        createdAt: "2026-12-24T12:00:00Z",
        status: "IN_REVIEW",
        trackingCode: "ARCO-1234ABCD",
        updatedAt: "2026-12-24T13:00:00Z",
        verifiedAt: "2026-12-24T12:05:00Z",
      },
      message: "OK",
      status: "200 OK",
      timestamp: "2026-12-24T13:00:00Z",
    });

    const result = await promise;
    expect(result.status).toBe("IN_REVIEW");
  });
});
