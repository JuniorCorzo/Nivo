import type { EnvironmentProviders, Provider } from "@angular/core";
import {
  ErrorHandler,
  inject,
  isDevMode,
  provideAppInitializer,
} from "@angular/core";
import { Router } from "@angular/router";
import {
  browserTracingIntegration,
  createErrorHandler,
  init,
  TraceService,
} from "@sentry/angular";

/** Runtime options used to configure Sentry error tracking and browser tracing. */
export interface SentryConfigOptions {
  dsn?: string;
  enabled?: boolean;
  environment?: string;
  release?: string;
  tracePropagationTargets?: (string | RegExp)[];
  tracesSampleRate?: number;
}

interface WindowWithEnv {
  __ENV__?: {
    SENTRY_DSN?: string;
  };
  SENTRY_DSN?: string;
}

interface GlobalWithProcess {
  process?: {
    env?: Record<string, string | undefined>;
  };
}

const isBoolean = (val: unknown): val is boolean =>
  Object.prototype.toString.call(val) === "[object Boolean]";

/**
 * Resolves configured Sentry DSN from global window or environment variables if available.
 */
export const getSentryDsn = (): string => {
  if ("window" in globalThis) {
    /* SAFETY: Window object in browser may contain optional runtime environment settings */
    const win = globalThis.window as WindowWithEnv;
    if (win.__ENV__?.SENTRY_DSN) {
      return win.__ENV__.SENTRY_DSN;
    }
    if (win.SENTRY_DSN) {
      return win.SENTRY_DSN;
    }
  }

  /* SAFETY: globalThis in SSR or Node.js environments may contain process */
  const globalWithProc = globalThis as typeof globalThis & GlobalWithProcess;
  const globalProc = globalWithProc.process;
  if (globalProc?.env?.["SENTRY_DSN"]) {
    return globalProc.env["SENTRY_DSN"];
  }

  return "";
};

/**
 * Determines whether Sentry should be initialized conditionally:
 * Only if explicit DSN is provided or in production (with a valid DSN).
 */
export const shouldInitializeSentry = (
  options?: SentryConfigOptions
): boolean => {
  if (options && isBoolean(options.enabled)) {
    return options.enabled;
  }

  const dsn = options?.dsn ?? getSentryDsn();
  const isProduction = !isDevMode();

  return Boolean(dsn) && (Boolean(options?.dsn) || isProduction);
};

const SENSITIVE_HEADER_NAMES = new Set([
  "authorization",
  "cookie",
  "set-cookie",
  "x-api-key",
]);

const SENSITIVE_DATA_KEYS = new Set([
  "authorization",
  "cedula",
  "celular",
  "cookie",
  "dni",
  "document",
  "documento",
  "email",
  "license_plate",
  "licenseplate",
  "mobile",
  "password",
  "phone",
  "placa",
  "plate",
  "secret",
  "set-cookie",
  "tel",
  "telefono",
  "token",
  "x-api-key",
]);

const EMAIL_PATTERN = /\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b/giu;
const PHONE_PATTERN =
  /(?<![\w-])(?:\+\d{1,3}[\s.-]?)?(?:\(?\d{3}\)?[\s.-]\d{3}[\s.-]\d{4}|\+\d{10,15}|3\d{9})(?![\w-])/gu;
const PLATE_PATTERN = /(?<![\w-])[A-Z]{3}[\s-]?(?:\d{3}|\d{2}[A-Z])(?![\w-])/gu;

const scrubPiiText = (input: string): string =>
  input
    .replace(EMAIL_PATTERN, "[EMAIL_REDACTED]")
    .replace(PHONE_PATTERN, "[PHONE_REDACTED]")
    .replace(PLATE_PATTERN, "[PLATE_REDACTED]");

const sanitizeRecord = (
  record: Record<string, unknown>
): Record<string, unknown> => {
  const sanitized: Record<string, unknown> = {};
  for (const [key, value] of Object.entries(record)) {
    if (SENSITIVE_DATA_KEYS.has(key.toLowerCase())) {
      sanitized[key] = "[REDACTED]";
    } else if (typeof value === "string") {
      sanitized[key] = scrubPiiText(value);
    } else if (
      value !== null &&
      typeof value === "object" &&
      !Array.isArray(value)
    ) {
      sanitized[key] = sanitizeRecord(value as Record<string, unknown>);
    } else {
      sanitized[key] = value;
    }
  }
  return sanitized;
};

/**
 * Strips personally identifiable information (PII) and sensitive data from Sentry breadcrumbs.
 */
export const sanitizeSentryBreadcrumb = (
  breadcrumb: Parameters<
    NonNullable<Parameters<typeof init>[0]["beforeBreadcrumb"]>
  >[0]
) => {
  if (breadcrumb.message) {
    breadcrumb.message = scrubPiiText(breadcrumb.message);
  }
  if (breadcrumb.data) {
    breadcrumb.data = sanitizeRecord(breadcrumb.data);
  }
  return breadcrumb;
};

/**
 * Strips personally identifiable information (PII), plates, emails, phones, and sensitive auth headers/cookies from Sentry events.
 */
export const sanitizeSentryEvent = (
  event: NonNullable<
    Parameters<NonNullable<Parameters<typeof init>[0]["beforeSend"]>>[0]
  >
) => {
  if (event.user) {
    delete event.user;
  }

  if (typeof event.message === "string") {
    event.message = scrubPiiText(event.message);
  }

  if (event.exception?.values) {
    for (const ex of event.exception.values) {
      if (typeof ex.value === "string") {
        ex.value = scrubPiiText(ex.value);
      }
    }
  }

  if (event.breadcrumbs) {
    for (const breadcrumb of event.breadcrumbs) {
      sanitizeSentryBreadcrumb(breadcrumb);
    }
  }

  if (event.extra) {
    event.extra = sanitizeRecord(event.extra);
  }

  if (event.request) {
    delete event.request.cookies;
    if (event.request.headers) {
      const sanitizedHeaders: Record<string, string> = {};
      for (const [key, value] of Object.entries(event.request.headers)) {
        if (!SENSITIVE_HEADER_NAMES.has(key.toLowerCase())) {
          sanitizedHeaders[key] = scrubPiiText(value);
        }
      }
      event.request.headers = sanitizedHeaders;
    }
    if (typeof event.request.query_string === "string") {
      event.request.query_string = scrubPiiText(event.request.query_string);
    }
    if (typeof event.request.data === "string") {
      event.request.data = scrubPiiText(event.request.data);
    } else if (
      event.request.data !== null &&
      typeof event.request.data === "object" &&
      !Array.isArray(event.request.data)
    ) {
      event.request.data = sanitizeRecord(
        event.request.data as Record<string, unknown>
      );
    }
  }

  return event;
};

/**
 * Initializes Sentry error tracking and tracing conditionally.
 * Returns true if Sentry was initialized, false otherwise.
 */
export const initSentry = (
  options?: SentryConfigOptions,
  initializer: (opts: Parameters<typeof init>[0]) => void = init
): boolean => {
  if (!shouldInitializeSentry(options)) {
    return false;
  }

  const dsn = options?.dsn ?? getSentryDsn();
  const isProduction = !isDevMode();

  initializer({
    beforeBreadcrumb: sanitizeSentryBreadcrumb,
    beforeSend: sanitizeSentryEvent,
    dsn,
    environment:
      options?.environment ?? (isProduction ? "production" : "development"),
    integrations: [browserTracingIntegration()],
    release: options?.release,
    tracePropagationTargets: options?.tracePropagationTargets ?? [
      "localhost",
      /^\/api/u,
    ],
    tracesSampleRate: options?.tracesSampleRate ?? (isProduction ? 0.2 : 1),
  });

  return true;
};

/**
 * Angular provider for Sentry ErrorHandler.
 */
export const provideSentryErrorHandler = (): Provider => ({
  provide: ErrorHandler,
  useValue: createErrorHandler({ showDialog: false }),
});

/**
 * Angular providers for Sentry TraceService and router tracing.
 */
export const provideSentryTracing = (): (Provider | EnvironmentProviders)[] => [
  {
    deps: [Router],
    provide: TraceService,
    useFactory: (router: Router) => new TraceService(router),
  },
  provideAppInitializer(() => {
    inject(TraceService, { optional: true });
  }),
];

/**
 * Combined provider setup for Sentry error handling and tracing.
 */
export const provideSentry = (
  options?: SentryConfigOptions
): (Provider | EnvironmentProviders)[] => {
  initSentry(options);
  return [provideSentryErrorHandler(), ...provideSentryTracing()];
};
