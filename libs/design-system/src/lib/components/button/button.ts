import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
} from "@angular/core";

import { LoaderComponent } from "../loader/index";
import type { LoaderSize, LoaderVariant } from "../loader/index";

/**
 * Interactive button supporting visual variants, size presets, and an inline loading state.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: "contents",
  },
  imports: [LoaderComponent],
  selector: "nv-button, button[nv-button], a[nv-button]",
  standalone: true,
  template: `
    <button
      [attr.nv-button]="''"
      [type]="type()"
      [disabled]="isDisabled()"
      [attr.aria-busy]="loading() ? 'true' : null"
      [class]="classes()"
    >
      @if (loading()) {
        <nv-loader [size]="loaderSize()" [variant]="loaderVariant()" />
      }
      <ng-content />
    </button>
  `,
})
export class ButtonComponent {
  /** Visual emphasis variant of the button. */
  readonly variant = input<
    "default" | "secondary" | "destructive" | "ghost" | "outline"
  >("default");
  /** Height and padding preset, including a square `icon` option. */
  readonly size = input<"sm" | "md" | "lg" | "icon">("md");
  /** Disables user interaction when `true`. */
  readonly disabled = input<boolean>(false);
  /** Displays an inline spinner, sets `aria-busy`, and disables interaction while `true`. */
  readonly loading = input<boolean>(false);
  /** Native HTML button `type` attribute. */
  readonly type = input<"button" | "submit" | "reset">("button");
  /** Additional CSS utility classes appended to the underlying `<button>` element. */
  readonly className = input<string>("", { alias: "class" });

  readonly isDisabled = computed(() => this.disabled() || this.loading());

  readonly loaderSize = computed<LoaderSize>(() =>
    this.size() === "lg" ? "md" : "sm"
  );

  readonly loaderVariant = computed<LoaderVariant>(() => {
    const v = this.variant();
    if (v === "destructive" || v === "default") {
      return "white";
    }
    return "default";
  });

  readonly classes = computed(() => {
    const base =
      "inline-flex items-center justify-center gap-2 rounded-md font-medium transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--ring)] disabled:pointer-events-none disabled:opacity-50 font-sans cursor-pointer";

    const variants = {
      default:
        "bg-[var(--primary)] text-[var(--primary-foreground)] hover:bg-[var(--primary)]/90 active:bg-[var(--primary)]/80",
      destructive:
        "bg-[var(--destructive)] text-[var(--destructive-foreground)] hover:bg-[var(--destructive)]/90 active:bg-[var(--destructive)]/80",
      ghost:
        "hover:bg-[var(--accent)] hover:text-[var(--accent-foreground)] active:bg-[var(--accent)]/80",
      outline:
        "border border-[var(--border)] bg-transparent hover:bg-[var(--accent)] hover:text-[var(--accent-foreground)] active:bg-[var(--accent)]/80",
      secondary:
        "bg-[var(--secondary)] text-[var(--secondary-foreground)] hover:bg-[var(--secondary)]/80 active:bg-[var(--secondary)]/70",
    } as const;

    const sizes = {
      icon: "h-10 w-10",
      lg: "h-10 px-8 text-base",
      md: "h-9 px-4 text-sm",
      sm: "h-8 px-3 text-xs",
    } as const;

    const loadingClass = this.loading() ? "cursor-wait" : "";

    return `${base} ${variants[this.variant()]} ${sizes[this.size()]} ${loadingClass} ${this.className()}`.trim();
  });
}
