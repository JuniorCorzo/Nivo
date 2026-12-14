import { HttpContext } from "@angular/common/http";
import type { WritableSignal } from "@angular/core";
import { computed, inject, Injectable, signal } from "@angular/core";
import { Router } from "@angular/router";
import { AuthenticationService } from "@core/api/generated/services";
import { ADD_WITH_CREDENTIALS } from "@core/http/context/add-with-credentials.token";
import { AUTHORIZED } from "@core/http/context/auth.token";
import { mapToLoginResponseModel } from "@core/mappers/auth.mapper";
import { UserService } from "@core/services/user/user-service";
import { APP_ROUTES } from "@shared/constants/app-routes.constant";
import type { Observable } from "rxjs";
import { catchError, EMPTY, finalize, map, of, throwError } from "rxjs";

/**
 * Manages user authentication state, in-memory JWT access tokens, session refresh, and logout flow.
 * Tracks a monotonic `sessionGeneration` counter to discard stale in-flight refresh responses after logout/re-login.
 */
@Injectable({
  providedIn: "root",
})
export class AuthService {
  private accessToken: WritableSignal<string | null> = signal(null);
  public accessTokenSignal = this.accessToken.asReadonly();
  public isAuthenticate = computed(() => !!this.accessTokenSignal());

  private sessionGeneration = signal<number>(0);
  public sessionGenerationSignal = this.sessionGeneration.asReadonly();

  private authController = inject(AuthenticationService);
  private router = inject(Router);
  private userService = inject(UserService);

  private static httpContext() {
    const httpContext = new HttpContext();
    httpContext.set(ADD_WITH_CREDENTIALS, true);
    httpContext.set(AUTHORIZED, false);
    return httpContext;
  }

  /** Authenticates with email/password credentials, stores the access token, and triggers current-user loading. */
  login(email: string, password: string): Observable<boolean> {
    return this.authController
      .login({ body: { email, password } }, AuthService.httpContext())
      .pipe(
        map((response) => mapToLoginResponseModel(response.data)),
        map(({ accessToken }) => {
          this.userService.clearCurrentUser();
          this.sessionGeneration.update((n) => n + 1);
          this.accessToken.set(accessToken);
          if (accessToken) {
            this.userService.loadCurrentUser().subscribe();
          }
          return !!accessToken;
        }),
        catchError(() => of(false))
      );
  }

  /** Requests a fresh access token using the HTTP-only refresh cookie, ignoring stale responses if the session generation changed. */
  refreshSession(): Observable<string | null> {
    const requestGeneration = this.sessionGenerationSignal();
    return this.authController
      .refreshSession({}, AuthService.httpContext())
      .pipe(
        map(({ data }) => {
          if (this.sessionGenerationSignal() !== requestGeneration) {
            return null;
          }
          const { accessToken } = data;
          this.accessToken.set(accessToken);
          if (accessToken) {
            this.userService.loadCurrentUser().subscribe();
          }
          return accessToken;
        }),
        catchError((failure: unknown) => {
          if (this.sessionGenerationSignal() !== requestGeneration) {
            return of(null);
          }
          return throwError(() => failure);
        })
      );
  }

  /** Clears local session state immediately, revokes the backend session cookie, and navigates to the login screen. */
  logout() {
    this.accessToken.set(null);
    this.userService.clearCurrentUser();
    this.sessionGeneration.update((n) => n + 1);
    const logoutGeneration = this.sessionGenerationSignal();
    this.authController
      .logout({}, AuthService.httpContext())
      .pipe(
        catchError(() => EMPTY),
        finalize(() => {
          if (this.sessionGenerationSignal() === logoutGeneration) {
            this.accessToken.set(null);
            this.userService.clearCurrentUser();
            this.router.navigate([APP_ROUTES.auth.login]);
          }
        })
      )
      .subscribe();
  }
}
