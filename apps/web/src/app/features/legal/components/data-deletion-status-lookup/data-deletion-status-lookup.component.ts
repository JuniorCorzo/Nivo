import { DatePipe } from "@angular/common";
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
  signal,
} from "@angular/core";
import { FormsModule } from "@angular/forms";
import type {
  DataDeletionRequestStatus,
  PublicDataDeletionStatus,
} from "@core/models/data-deletion-request.model";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideHash, lucideMail, lucideSearch } from "@ng-icons/lucide";
import {
  AlertComponent,
  BadgeComponent,
  ButtonComponent,
  CardComponent,
  CardContentComponent,
  CardDescriptionComponent,
  CardHeaderComponent,
  CardTitleComponent,
  InputComponent,
} from "@nivo-sass/design-system";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";

type StatusBadgeVariant =
  | "default"
  | "destructive"
  | "info"
  | "success"
  | "warning";

const STATUS_BADGE_MAP: Record<DataDeletionRequestStatus, StatusBadgeVariant> =
  {
    COMPLETED: "success",
    IN_REVIEW: "info",
    PENDING_VERIFICATION: "warning",
    REJECTED: "destructive",
    VERIFIED: "info",
  };

@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DatePipe,
    FormsModule,
    NgIcon,
    AlertComponent,
    BadgeComponent,
    ButtonComponent,
    CardComponent,
    CardContentComponent,
    CardDescriptionComponent,
    CardHeaderComponent,
    CardTitleComponent,
    InputComponent,
  ],
  providers: [
    provideIcons({
      lucideHash,
      lucideMail,
      lucideSearch,
    }),
  ],
  selector: "app-data-deletion-status-lookup",
  standalone: true,
  templateUrl: "./data-deletion-status-lookup.component.html",
})
export class DataDeletionStatusLookupComponent {
  readonly loading = input<boolean>(false);
  readonly error = input<string | null>(null);
  readonly result = input<PublicDataDeletionStatus | null>(null);

  readonly lookup = output<{ trackingCode: string; email: string }>();

  protected readonly texts = APP_TEXTS.dataDeletion.statusLookup;
  protected readonly statusLabels = APP_TEXTS.dataDeletion.statusLabels;

  protected readonly trackingCode = signal("");
  protected readonly email = signal("");

  protected readonly badgeVariant = computed<StatusBadgeVariant>(() => {
    const current = this.result();
    if (!current) {
      return "default";
    }
    return STATUS_BADGE_MAP[current.status];
  });

  protected readonly canSubmit = computed(
    () =>
      !this.loading() &&
      this.trackingCode().trim().length > 0 &&
      this.email().trim().length > 0
  );

  protected onLookup(): void {
    if (!this.canSubmit()) {
      return;
    }
    this.lookup.emit({
      email: this.email().trim(),
      trackingCode: this.trackingCode().trim(),
    });
  }
}
