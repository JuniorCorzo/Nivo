import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
} from "@angular/core";

type AlertVariant = "default" | "destructive" | "info" | "success" | "warning";

/**
 * Inline status banner that communicates contextual feedback with `role="alert"`.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    "[class]": "classes()",
    role: "alert",
  },
  selector: "nv-alert",
  standalone: true,
  template: `
    @if (icon()) {
      <span class="mr-2">{{ icon() }}</span>
    }
    @if (title()) {
      <h4 class="mb-1 font-sans leading-none font-semibold tracking-tight">
        {{ title() }}
      </h4>
    }
    <ng-content />
  `,
})
export class AlertComponent {
  /** Visual style representing the severity or semantic tone of the alert. */
  readonly variant = input<AlertVariant>("default");
  /** Optional heading displayed above the projected alert message. */
  readonly title = input<string | undefined>();
  /** Optional icon text or symbol rendered before the alert title. */
  readonly icon = input<string | undefined>();

  readonly classes = computed(() => {
    const base =
      "relative block w-full rounded-lg border p-4 font-sans text-sm";

    const variants = {
      default:
        "bg-[var(--background)] text-[var(--foreground)] border-[var(--border)]",
      destructive:
        "bg-[var(--destructive)]/10 text-[var(--foreground)] border-[var(--destructive)]/40",
      info: "bg-[var(--info)]/10 text-[var(--foreground)] border-[var(--info)]/40",
      success:
        "bg-[var(--success)]/10 text-[var(--foreground)] border-[var(--success)]/40",
      warning:
        "bg-[var(--warning)]/10 text-[var(--foreground)] border-[var(--warning)]/40",
    } satisfies Record<AlertVariant, string>;

    return `${base} ${variants[this.variant()]}`;
  });
}
