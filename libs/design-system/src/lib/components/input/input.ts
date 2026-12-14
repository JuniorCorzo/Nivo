import {
  Component,
  input,
  computed,
  ChangeDetectionStrategy,
  forwardRef,
  signal,
  effect,
} from "@angular/core";
import type { ControlValueAccessor } from "@angular/forms";
import { NG_VALUE_ACCESSOR } from "@angular/forms";
import type { ValidationError } from "@angular/forms/signals";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideEye, lucideEyeClosed } from "@ng-icons/lucide";

let nextInputId = 0;

/**
 * Form text input with label, leading icon, password visibility toggle, hints, and validation error display.
 * Implements {@link ControlValueAccessor} for Angular forms integration.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgIcon],
  providers: [
    provideIcons({ lucideEye, lucideEyeClosed }),
    {
      multi: true,
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => InputComponent),
    },
  ],
  selector: "nv-input",
  standalone: true,
  styles: `
    input::placeholder {
      color: var(--muted-foreground);
      opacity: 1;
    }
  `,
  template: `
    <div class="flex flex-col gap-1.5">
      @if (label()) {
        <label
          [for]="id()"
          class="font-sans text-sm font-medium text-[var(--foreground)]"
        >
          {{ label() }}
          @if (required()) {
            <span class="ml-0.5 text-[var(--destructive)]" aria-hidden="true"
              >*</span
            >
          }
        </label>
      }
      <div class="relative">
        <div class="relative">
          @if (startIcon()) {
            <ng-icon
              [name]="startIcon()!"
              size="16"
              class="pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-[var(--muted-foreground)]"
              aria-hidden="true"
            />
          }
          <input
            [id]="id()"
            [attr.aria-describedby]="ariaDescribedBy()"
            [attr.aria-invalid]="hasErrors() ? 'true' : null"
            [type]="actualType()"
            [placeholder]="placeholder()"
            [disabled]="isDisabled()"
            [value]="innerValue()"
            (input)="onInput($event)"
            (blur)="onBlur()"
            [class]="classes()"
          />
          @if (type() === "password") {
            <button
              type="button"
              class="absolute top-1/2 right-3 -translate-y-1/2 text-[var(--muted-foreground)] transition-colors hover:text-[var(--foreground)]"
              [disabled]="isDisabled()"
              [attr.aria-label]="
                showPassword() ? 'Hide password' : 'Show password'
              "
              (click)="togglePasswordVisibility()"
            >
              <ng-icon
                [name]="showPassword() ? 'lucideEyeClosed' : 'lucideEye'"
                size="16"
              />
            </button>
          }
        </div>
      </div>
      @if (hasErrors()) {
        <ul
          class="mt-1 space-y-1 font-sans text-xs text-[var(--destructive)]"
          aria-live="polite"
          role="alert"
          [id]="id() + '-error'"
        >
          @for (err of error(); track $index) {
            <li>
              {{ err.message }}
            </li>
          }
        </ul>
      }
      @if (hint() && !hasErrors()) {
        <p
          class="font-sans text-xs text-[var(--muted-foreground)]"
          [id]="id() + '-hint'"
        >
          {{ hint() }}
        </p>
      }
    </div>
  `,
})
export class InputComponent implements ControlValueAccessor {
  /** Unique element ID linking the `<label>`, `<input>`, and error/hint descriptions. */
  readonly id = input<string>(`nv-input-${++nextInputId}`);
  /** Optional label text rendered above the input field. */
  readonly label = input<string>("");
  /** Displays a required asterisk next to the label when `true`. */
  readonly required = input<boolean>(false);
  /** Native HTML input `type` (e.g., `text`, `email`, `password`, `number`). */
  readonly type = input<string>("text");
  /** Placeholder text displayed when the field is empty. */
  readonly placeholder = input<string>("");
  /** Disables user input when `true`. */
  readonly disabled = input<boolean>(false);
  private readonly formDisabled = signal(false);
  readonly isDisabled = computed(() => this.disabled() || this.formDisabled());

  /** Optional `@ng-icons` icon name rendered inside the leading edge of the input. */
  readonly startIcon = input<string | undefined>();
  /** Validation errors displayed below the field; switches border styling to destructive when non-empty. */
  readonly error = input<
    ValidationError.WithFieldTree[] | Array<{ message: string }> | undefined
  >();
  /** Helper text displayed beneath the input when there are no validation errors. */
  readonly hint = input<string>("");
  readonly hasErrors = computed(() => (this.error()?.length ?? 0) > 0);

  readonly ariaDescribedBy = computed(() => {
    if (this.hasErrors()) {
      return `${this.id()}-error`;
    }
    if (this.hint()) {
      return `${this.id()}-hint`;
    }
    return null;
  });

  readonly showPassword = signal(false);
  readonly actualType = computed(() =>
    this.type() === "password" && this.showPassword() ? "text" : this.type()
  );

  readonly innerValue = signal("");
  /** Initial or externally synced value written to the internal input signal. */
  readonly value = input<string>("");

  private onModelChange?: (value: string) => void;
  private onModelTouched?: () => void;

  constructor() {
    effect(() => {
      const val = this.value();
      if (val) {
        this.innerValue.set(val);
      }
    });
  }

  togglePasswordVisibility(): void {
    this.showPassword.update((v) => !v);
  }

  onBlur(): void {
    this.onModelTouched?.();
  }

  onInput(event: Event): void {
    /* SAFETY: event.target is guaranteed to be an HTMLInputElement for this input element */
    const target = event.target as HTMLInputElement;
    this.innerValue.set(target.value);
    this.onModelChange?.(this.innerValue());
  }

  readonly classes = computed(() => {
    const base =
      "flex h-10 w-full rounded-md border bg-transparent px-3 py-2 text-sm font-sans transition-colors file:border-0 file:bg-transparent file:text-sm file:font-medium focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-[var(--ring)] disabled:cursor-not-allowed disabled:opacity-50 placeholder:text-[var(--muted-foreground)]";
    const errorClass = this.hasErrors()
      ? "border-[var(--destructive)] focus-visible:ring-[var(--destructive)]"
      : "border-[var(--input)]";
    const startIconClass = this.startIcon() ? "pl-9" : "";
    const passwordClass = this.type() === "password" ? "pr-10" : "";

    return `${base} ${errorClass} ${startIconClass} ${passwordClass} text-[var(--foreground)]`.trim();
  });

  writeValue(value: string): void {
    this.innerValue.set(value ?? "");
  }

  registerOnChange(fn: (value: string) => void): void {
    this.onModelChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onModelTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.formDisabled.set(isDisabled);
  }
}
