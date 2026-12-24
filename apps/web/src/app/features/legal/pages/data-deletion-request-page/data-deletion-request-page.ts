import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from "@angular/core";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { ActivatedRoute, RouterLink } from "@angular/router";
import type {
  PublicDataDeletionStatus,
  SubmitDataDeletionPayload,
  SubmitDataDeletionResponse,
} from "@core/models/data-deletion-request.model";
import { DataDeletionRequestService } from "@core/services/data-deletion-request.service";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideArrowLeft, lucideShieldCheck } from "@ng-icons/lucide";
import {
  AlertComponent,
  TypographyH1,
  TypographyP,
} from "@nivo-sass/design-system";
import { APP_ROUTES } from "@shared/constants/app-routes.constant";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";
import { finalize } from "rxjs";

import { DataDeletionStatusLookupComponent } from "../../components/data-deletion-status-lookup/data-deletion-status-lookup.component";
import { DataDeletionSubmitFormComponent } from "../../components/data-deletion-submit-form/data-deletion-submit-form.component";

@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    RouterLink,
    NgIcon,
    AlertComponent,
    TypographyH1,
    TypographyP,
    DataDeletionSubmitFormComponent,
    DataDeletionStatusLookupComponent,
  ],
  providers: [
    provideIcons({
      lucideArrowLeft,
      lucideShieldCheck,
    }),
  ],
  selector: "app-data-deletion-request-page",
  standalone: true,
  templateUrl: "./data-deletion-request-page.html",
})
export class DataDeletionRequestPageComponent {
  private readonly service = inject(DataDeletionRequestService);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly texts = APP_TEXTS.dataDeletion;
  protected readonly privacyRoute = APP_ROUTES.legal.privacyPolicy;

  protected readonly submitLoading = signal(false);
  protected readonly submitError = signal<string | null>(null);
  protected readonly submittedRequest =
    signal<SubmitDataDeletionResponse | null>(null);

  protected readonly lookupLoading = signal(false);
  protected readonly lookupError = signal<string | null>(null);
  protected readonly lookupResult = signal<PublicDataDeletionStatus | null>(
    null
  );

  protected readonly verificationLoading = signal(false);
  protected readonly verificationError = signal<string | null>(null);
  protected readonly verifiedRequest = signal<PublicDataDeletionStatus | null>(
    null
  );

  constructor() {
    this.route.queryParamMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const token = params.get("token")?.trim();
        if (!token) {
          return;
        }
        this.verifyToken(token);
      });
  }

  protected handleSubmit(payload: SubmitDataDeletionPayload): void {
    this.submitLoading.set(true);
    this.submitError.set(null);

    this.service
      .submitRequest(payload)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.submitLoading.set(false))
      )
      .subscribe({
        error: () => this.submitError.set(this.texts.submitForm.errorMessage),
        next: (response) => this.submittedRequest.set(response),
      });
  }

  protected handleResetSubmit(): void {
    this.submittedRequest.set(null);
    this.submitError.set(null);
  }

  protected handleLookup(query: { trackingCode: string; email: string }): void {
    this.lookupLoading.set(true);
    this.lookupError.set(null);
    this.lookupResult.set(null);

    this.service
      .getStatus(query.trackingCode, query.email)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.lookupLoading.set(false))
      )
      .subscribe({
        error: () => this.lookupError.set(this.texts.statusLookup.errorMessage),
        next: (status) => this.lookupResult.set(status),
      });
  }

  private verifyToken(token: string): void {
    this.verificationLoading.set(true);
    this.verificationError.set(null);
    this.verifiedRequest.set(null);

    this.service
      .verifyRequest(token)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.verificationLoading.set(false))
      )
      .subscribe({
        error: () =>
          this.verificationError.set(this.texts.verification.errorMessage),
        next: (status) => this.verifiedRequest.set(status),
      });
  }
}
