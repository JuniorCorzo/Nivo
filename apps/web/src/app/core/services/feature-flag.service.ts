import { inject, Injectable, signal } from "@angular/core";
import { PublicConfigurationService } from "@core/api/generated/services/public-configuration.service";
import { catchError, of, tap } from "rxjs";
import type { Observable } from "rxjs";

/**
 * Loads and exposes remote feature flags from the public backend configuration endpoint.
 */
@Injectable({
  providedIn: "root",
})
export class FeatureFlagService {
  private readonly publicConfigService = inject(PublicConfigurationService);
  private readonly isEnabledSignal = signal<boolean>(false);
  private readonly isPaymentEnabledSignal = signal<boolean>(false);

  /** Whether self-service tenant/account registration is currently enabled. */
  readonly accountCreationEnabled = this.isEnabledSignal.asReadonly();
  /** Whether online payment link settlement is currently enabled. */
  readonly paymentEnabled = this.isPaymentEnabledSignal.asReadonly();

  /** Fetches remote configuration flags and updates local signals, failing gracefully on network errors. */
  loadRemoteConfig(): Observable<unknown> {
    return this.publicConfigService.getConfig().pipe(
      tap((res) => {
        if (
          res?.accountCreationEnabled === true ||
          res?.accountCreationEnabled === false
        ) {
          this.isEnabledSignal.set(res.accountCreationEnabled);
        }
        if (res?.paymentEnabled === true || res?.paymentEnabled === false) {
          this.isPaymentEnabledSignal.set(res.paymentEnabled);
        }
      }),
      catchError(() => of(null))
    );
  }
}
