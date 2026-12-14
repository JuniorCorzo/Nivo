import type {
  HttpHandlerFn,
  HttpInterceptorFn,
  HttpRequest,
} from "@angular/common/http";
import { HttpErrorResponse } from "@angular/common/http";
import { inject } from "@angular/core";
import { AuthService } from "@core/services/auth-service";
import {
  BehaviorSubject,
  catchError,
  filter,
  finalize,
  map,
  mergeMap,
  of,
  switchMap,
  take,
  tap,
  throwError,
} from "rxjs";

import { AUTHORIZED } from "../context/auth.token";

type RefreshResult = { token: string } | { error: unknown };

class StaleSessionError extends Error {
  constructor() {
    super("Session invalidated during refresh");
    this.name = "StaleSessionError";
  }
}

let isRefresh = false;
const refreshResult$ = new BehaviorSubject<RefreshResult | null>(null);

/**
 * Resets internal refresh-in-flight state between unit tests.
 *
 * @internal
 */
export const _resetRefreshTokenState = () => {
  isRefresh = false;
  refreshResult$.next(null);
};

const withToken = (req: HttpRequest<unknown>, token: string) =>
  req.clone({
    setHeaders: {
      Authorization: `Bearer ${token}`,
    },
  });

const retryWithToken = (
  req: HttpRequest<unknown>,
  next: HttpHandlerFn,
  token: string,
  authService: AuthService
) =>
  next(withToken(req, token)).pipe(
    catchError((retryError: unknown) => {
      if (
        retryError instanceof HttpErrorResponse &&
        retryError.status === 401
      ) {
        authService.logout();
      }
      return throwError(() => retryError);
    })
  );

const refreshToken = (
  req: HttpRequest<unknown>,
  next: HttpHandlerFn,
  authService: AuthService
) => {
  isRefresh = true;
  refreshResult$.next(null);

  let settled = false;
  const publish = (result: RefreshResult) => {
    settled = true;
    isRefresh = false;
    refreshResult$.next(result);
  };

  return authService.refreshSession().pipe(
    map((token): RefreshResult =>
      token ? { token } : { error: new StaleSessionError() }
    ),
    catchError((failure: unknown) => {
      authService.logout();
      return of<RefreshResult>({ error: failure });
    }),
    tap(publish),
    finalize(() => {
      if (!settled) {
        publish({ error: new StaleSessionError() });
      }
    }),
    switchMap((result) =>
      "token" in result
        ? retryWithToken(req, next, result.token, authService)
        : throwError(() => result.error)
    )
  );
};

const handleUnauthorized = (
  req: HttpRequest<unknown>,
  next: HttpHandlerFn,
  authService: AuthService
) => {
  if (!isRefresh) {
    return refreshToken(req, next, authService);
  }

  return refreshResult$.pipe(
    filter((result): result is RefreshResult => result !== null),
    take(1),
    mergeMap((result) =>
      "error" in result
        ? throwError(() => result.error)
        : retryWithToken(req, next, result.token, authService)
    )
  );
};

/**
 * HTTP interceptor that transparently refreshes an expired access token on `401 Unauthorized` responses
 * for authorized requests, queueing concurrent failures behind a single in-flight refresh call.
 */
export const refreshTokenInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.context.get(AUTHORIZED)) {
    return next(req);
  }
  const authService = inject(AuthService);
  return next(req).pipe(
    catchError((httpError: HttpErrorResponse) => {
      const { status } = httpError;
      if (status !== 401) {
        return throwError(() => httpError);
      }

      return handleUnauthorized(req, next, authService);
    })
  );
};
