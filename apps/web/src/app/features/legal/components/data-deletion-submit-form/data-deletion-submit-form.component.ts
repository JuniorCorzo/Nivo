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
  SubmitDataDeletionPayload,
  SubmitDataDeletionResponse,
} from "@core/models/data-deletion-request.model";
import { NgIcon, provideIcons } from "@ng-icons/core";
import {
  lucideCar,
  lucideCheckCircle2,
  lucideFileText,
  lucideMail,
  lucideSend,
  lucideUser,
} from "@ng-icons/lucide";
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

@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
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
      lucideCar,
      lucideCheckCircle2,
      lucideFileText,
      lucideMail,
      lucideSend,
      lucideUser,
    }),
  ],
  selector: "app-data-deletion-submit-form",
  standalone: true,
  templateUrl: "./data-deletion-submit-form.component.html",
})
export class DataDeletionSubmitFormComponent {
  readonly loading = input<boolean>(false);
  readonly error = input<string | null>(null);
  readonly submitted = input<SubmitDataDeletionResponse | null>(null);

  readonly submitForm = output<SubmitDataDeletionPayload>();
  readonly resetForm = output<void>();

  protected readonly texts = APP_TEXTS.dataDeletion.submitForm;
  protected readonly statusLabels = APP_TEXTS.dataDeletion.statusLabels;

  protected readonly email = signal("");
  protected readonly fullName = signal("");
  protected readonly licensePlate = signal("");
  protected readonly reason = signal("");
  protected readonly emailTouched = signal(false);

  protected readonly isEmailValid = computed(() => {
    const value = this.email().trim();
    return value.length > 0 && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value);
  });

  protected readonly emailErrors = computed(() => {
    if (!this.emailTouched() || this.isEmailValid()) {
      return undefined;
    }
    return [{ message: this.texts.validationEmail }];
  });

  protected onSubmit(): void {
    this.emailTouched.set(true);
    if (!this.isEmailValid() || this.loading()) {
      return;
    }
    const payload: SubmitDataDeletionPayload = {
      email: this.email().trim(),
      fullName: this.fullName().trim() || undefined,
      licensePlate: this.licensePlate().trim() || undefined,
      reason: this.reason().trim() || undefined,
    };
    this.submitForm.emit(payload);
  }

  protected onReset(): void {
    this.email.set("");
    this.fullName.set("");
    this.licensePlate.set("");
    this.reason.set("");
    this.emailTouched.set(false);
    this.resetForm.emit();
  }
}
