import { TestBed } from "@angular/core/testing";
import type { ComponentFixture } from "@angular/core/testing";
import {
  ActivatedRoute,
  convertToParamMap,
  provideRouter,
} from "@angular/router";
import { DataDeletionRequestService } from "@core/services/data-deletion-request.service";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";
import { of, throwError } from "rxjs";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { DataDeletionRequestPageComponent } from "./data-deletion-request-page";

interface MockDeletionService {
  submitRequest: ReturnType<typeof vi.fn>;
  verifyRequest: ReturnType<typeof vi.fn>;
  getStatus: ReturnType<typeof vi.fn>;
}

describe("DataDeletionRequestPageComponent", () => {
  let serviceMock: MockDeletionService;

  const createFixture = async (
    queryParams: Record<string, string> = {}
  ): Promise<ComponentFixture<DataDeletionRequestPageComponent>> => {
    await TestBed.configureTestingModule({
      imports: [DataDeletionRequestPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: DataDeletionRequestService,
          useValue: serviceMock,
        },
        {
          provide: ActivatedRoute,
          useValue: {
            queryParamMap: of(convertToParamMap(queryParams)),
          },
        },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(DataDeletionRequestPageComponent);
    fixture.detectChanges();
    return fixture;
  };

  beforeEach(() => {
    serviceMock = {
      getStatus: vi.fn(),
      submitRequest: vi.fn(),
      verifyRequest: vi.fn(),
    };
  });

  it("should render title and both submit and status lookup sections", async () => {
    const fixture = await createFixture();
    /* SAFETY: Fixture native element is an HTMLElement */
    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector("h1")?.textContent).toContain(
      APP_TEXTS.dataDeletion.title
    );
    expect(compiled.textContent).toContain(
      APP_TEXTS.dataDeletion.submitForm.title
    );
    expect(compiled.textContent).toContain(
      APP_TEXTS.dataDeletion.statusLookup.title
    );
  });

  it("should verify token automatically when ?token= query param is present", async () => {
    serviceMock.verifyRequest.mockReturnValue(
      of({
        createdAt: "2026-12-24T12:00:00Z",
        status: "VERIFIED",
        trackingCode: "ARCO-VERIFY01",
        updatedAt: "2026-12-24T12:10:00Z",
        verifiedAt: "2026-12-24T12:10:00Z",
      })
    );

    const fixture = await createFixture({ token: "sample-token" });
    await fixture.whenStable();
    fixture.detectChanges();

    expect(serviceMock.verifyRequest).toHaveBeenCalledWith("sample-token");
    /* SAFETY: Fixture native element is an HTMLElement */
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain(
      APP_TEXTS.dataDeletion.verification.successTitle
    );
    expect(compiled.textContent).toContain("ARCO-VERIFY01");
  });

  it("should display verification error when token verification fails", async () => {
    serviceMock.verifyRequest.mockReturnValue(
      throwError(() => new Error("Invalid token"))
    );

    const fixture = await createFixture({ token: "expired-token" });
    await fixture.whenStable();
    fixture.detectChanges();

    /* SAFETY: Fixture native element is an HTMLElement */
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain(
      APP_TEXTS.dataDeletion.verification.errorTitle
    );
  });
});
