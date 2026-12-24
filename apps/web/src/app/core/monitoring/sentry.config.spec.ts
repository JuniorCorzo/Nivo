import { ErrorHandler } from "@angular/core";
import { TestBed } from "@angular/core/testing";
import { provideRouter, Router } from "@angular/router";
import type { init } from "@sentry/angular";
import { TraceService } from "@sentry/angular";

import {
  getSentryDsn,
  initSentry,
  provideSentry,
  provideSentryErrorHandler,
  provideSentryTracing,
  sanitizeSentryBreadcrumb,
  sanitizeSentryEvent,
  shouldInitializeSentry,
} from "./sentry.config";

interface GlobalWithProcess {
  process?: {
    env?: Record<string, string | undefined>;
  };
}

const getProcessEnv = (): Record<string, string | undefined> | undefined => {
  /* SAFETY: globalThis in Node/Vitest environments may expose process.env */
  return (globalThis as typeof globalThis & GlobalWithProcess).process?.env;
};

describe("sentry.config", () => {
  const originalEnv = { ...getProcessEnv() };

  afterEach(() => {
    const env = getProcessEnv();
    if (env) {
      for (const key of Object.keys(env)) {
        if (!(key in originalEnv)) {
          delete env[key];
        }
      }
      Object.assign(env, originalEnv);
    }
  });

  describe("getSentryDsn", () => {
    it("should return empty string if no environment variable or window is configured", () => {
      delete getProcessEnv()?.["SENTRY_DSN"];
      const dsn = getSentryDsn();
      expect(dsn).toBe("");
    });
  });

  describe("shouldInitializeSentry", () => {
    it("should return options.enabled if specified as boolean", () => {
      expect(
        shouldInitializeSentry({
          dsn: "https://test@sentry.io/1",
          enabled: false,
        })
      ).toBe(false);
      expect(shouldInitializeSentry({ enabled: true })).toBe(true);
    });

    it("should return true when dsn is explicitly provided", () => {
      expect(shouldInitializeSentry({ dsn: "https://test@sentry.io/1" })).toBe(
        true
      );
    });

    it("should return false when no dsn is provided and in dev mode", () => {
      delete getProcessEnv()?.["SENTRY_DSN"];
      expect(shouldInitializeSentry()).toBe(false);
    });
  });

  describe("initSentry", () => {
    it("should not invoke initializer if shouldInitializeSentry returns false", () => {
      const mockInit = vi.fn();
      const result = initSentry({ enabled: false }, mockInit);
      expect(result).toBe(false);
      expect(mockInit).not.toHaveBeenCalled();
    });

    it("should invoke initializer with default tracePropagationTargets when not provided", () => {
      const mockInit = vi.fn();
      const dsn = "https://example@sentry.io/123";
      const result = initSentry({ dsn }, mockInit);

      expect(result).toBe(true);
      expect(mockInit).toHaveBeenCalledWith(
        expect.objectContaining({
          dsn,
          tracePropagationTargets: ["localhost", /^\/api/u],
        })
      );
    });

    it("should invoke initializer with custom tracePropagationTargets when provided", () => {
      const mockInit = vi.fn();
      const dsn = "https://example@sentry.io/123";
      const customTargets = ["https://api.example.com", /^\/v1/u];
      const result = initSentry(
        { dsn, tracePropagationTargets: customTargets },
        mockInit
      );

      expect(result).toBe(true);
      expect(mockInit).toHaveBeenCalledWith(
        expect.objectContaining({
          dsn,
          tracePropagationTargets: customTargets,
        })
      );
    });

    it("should register beforeSend to strip sensitive fields and PII", () => {
      const mockInit = vi.fn();
      const dsn = "https://example@sentry.io/123";
      initSentry({ dsn }, mockInit);

      const calledOptions = mockInit.mock.calls[0]?.[0] as Parameters<
        typeof init
      >[0];

      expect(calledOptions?.beforeSend).toBe(sanitizeSentryEvent);
      expect(calledOptions?.beforeBreadcrumb).toBe(sanitizeSentryBreadcrumb);

      const sanitized = sanitizeSentryEvent({
        breadcrumbs: [
          {
            data: {
              note: "Contact +57 300 123 4567",
              plate: "ABC123",
            },
            message: "Driver driver@example.com checked in ABC-12D",
          },
        ],
        exception: {
          values: [
            {
              value:
                "Lookup failed for plate XYZ98A email owner@nivo.dev phone 3001234567",
            },
          ],
        },
        extra: {
          detail: "Plate KLM456 belongs to test@nivo.dev",
          phone: "3001234567",
        },
        message: "Error for driver@example.com plate ABC123",
        request: {
          cookies: { refresh_token: "secret" },
          headers: {
            Authorization: "Bearer token",
            "Content-Type": "application/json",
            Cookie: "session=abc",
          },
          query_string: "plate=ABC123&email=driver@example.com",
          url: "https://nivo.dev/api/tickets",
        },
        type: undefined,
        user: {
          email: "driver@example.com",
          id: "u-123",
          ip_address: "190.1.2.3",
          username: "juan",
        },
      });

      expect(sanitized.user).toBeUndefined();
      expect(sanitized.message).toBe(
        "Error for [EMAIL_REDACTED] plate [PLATE_REDACTED]"
      );
      expect(sanitized.exception?.values?.[0]?.value).toBe(
        "Lookup failed for plate [PLATE_REDACTED] email [EMAIL_REDACTED] phone [PHONE_REDACTED]"
      );
      expect(sanitized.extra).toEqual({
        detail: "Plate [PLATE_REDACTED] belongs to [EMAIL_REDACTED]",
        phone: "[REDACTED]",
      });
      expect(sanitized.breadcrumbs?.[0]).toEqual({
        data: {
          note: "Contact [PHONE_REDACTED]",
          plate: "[REDACTED]",
        },
        message: "Driver [EMAIL_REDACTED] checked in [PLATE_REDACTED]",
      });
      expect(sanitized.request).toEqual({
        headers: {
          "Content-Type": "application/json",
        },
        query_string: "plate=[PLATE_REDACTED]&email=[EMAIL_REDACTED]",
        url: "https://nivo.dev/api/tickets",
      });
    });
  });

  describe("provideSentryErrorHandler", () => {
    it("should provide ErrorHandler", () => {
      /* SAFETY: ErrorHandler provider returns object with provide and useValue properties */
      const provider = provideSentryErrorHandler() as {
        provide: unknown;
        useValue: unknown;
      };
      expect(provider.provide).toBe(ErrorHandler);
      expect(provider.useValue).toBeDefined();
    });
  });

  describe("provideSentryTracing", () => {
    it("should include TraceService provider configured with Router factory", () => {
      const providers = provideSentryTracing();
      /* SAFETY: First provider in provideSentryTracing is the TraceService FactoryProvider */
      const traceProvider = providers[0] as {
        deps: [typeof Router];
        provide: typeof TraceService;
        useFactory: (router: Router) => TraceService;
      };

      expect(traceProvider.provide).toBe(TraceService);
      expect(traceProvider.deps).toEqual([Router]);
      TestBed.configureTestingModule({
        providers: [provideRouter([])],
      });
      const router = TestBed.inject(Router);
      const instance = traceProvider.useFactory(router);
      expect(instance).toBeInstanceOf(TraceService);
    });
  });

  describe("provideSentry", () => {
    it("should initialize sentry and return combined providers", () => {
      const providers = provideSentry({
        dsn: "https://test@sentry.io/1",
        tracePropagationTargets: ["localhost", /^\/api/u],
      });
      expect(providers.length).toBeGreaterThan(0);
    });
  });
});
