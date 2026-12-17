import {
  HttpClient,
  provideHttpClient,
  withFetch,
  withInterceptors,
} from "@angular/common/http";
import type { ApplicationConfig } from "@angular/core";
import {
  inject,
  isDevMode,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
  provideZonelessChangeDetection,
} from "@angular/core";
import {
  TitleStrategy,
  provideRouter,
  withComponentInputBinding,
  withViewTransitions,
} from "@angular/router";
import { provideServiceWorker } from "@angular/service-worker";
import { addWithCredentialsInterceptor } from "@core/http/interceptors/add-with-credentials.interceptor";
import { authInterceptor } from "@core/http/interceptors/auth-interceptor";
import { refreshTokenInterceptor } from "@core/http/interceptors/refresh-token-interceptor";
import { provideSentry } from "@core/monitoring/sentry.config";
import { AuthService } from "@core/services/auth-service";
import { FeatureFlagService } from "@core/services/feature-flag.service";
import { AppTitleStrategy } from "@core/title/app-title-strategy";
import { provideNgIconLoader, withCaching } from "@ng-icons/core";
import { provideHotToastConfig } from "@ngxpert/hot-toast";
import { catchError, of } from "rxjs";

import { routes } from "./app.routes";
import { provideApiConfiguration } from "./core/api/generated/api-configuration";
import { errorInterceptor } from "./core/http/interceptors/error-interceptor";

export const appConfig: ApplicationConfig = {
  providers: [
    provideApiConfiguration("/api"),
    provideBrowserGlobalErrorListeners(),
    provideZonelessChangeDetection(),
    provideRouter(
      routes,
      withComponentInputBinding(),
      withViewTransitions({ skipInitialTransition: true })
    ),
    ...provideSentry({
      tracePropagationTargets: ["localhost", /^\/api/u],
    }),
    { provide: TitleStrategy, useClass: AppTitleStrategy },
    provideHotToastConfig({
      autoClose: true,
      duration: 3000,
      position: "top-right",
      style: {
        background: "var(--background)",
        border: "1px solid var(--border)",
        color: "var(--foreground)",
        padding: "0",
      },
      usePopover: false,
    }),
    provideHttpClient(
      withFetch(),
      withInterceptors([
        addWithCredentialsInterceptor,
        errorInterceptor,
        authInterceptor,
        refreshTokenInterceptor,
      ])
    ),
    provideNgIconLoader((name) => {
      const http = inject(HttpClient);
      return http.get(`assets/icons/${name}.svg`, { responseType: "text" });
    }, withCaching()),
    provideAppInitializer(() =>
      inject(AuthService)
        .refreshSession()
        .pipe(catchError(() => of(null)))
    ),
    provideAppInitializer(() => inject(FeatureFlagService).loadRemoteConfig()),
    provideServiceWorker("ngsw-worker.js", {
      enabled: !isDevMode(),
      registrationStrategy: "registerWhenStable:30000",
    }),
  ],
};
