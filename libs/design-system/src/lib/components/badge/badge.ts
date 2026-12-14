import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
} from "@angular/core";

/** Visual style variants supported by {@link BadgeComponent}. */
export type BadgeVariant =
  | "default"
  | "secondary"
  | "destructive"
  | "success"
  | "warning"
  | "info"
  | "outline";

/**
 * Compact pill label for displaying status indicators, categories, or counts.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    "[class]": "classes()",
  },
  selector: "nv-badge",
  standalone: true,
  template: `<ng-content />`,
})
export class BadgeComponent {
  /** Visual tone and border style of the badge. */
  readonly variant = input<BadgeVariant>("default");

  readonly classes = computed(() => {
    const base =
      "inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold transition-colors font-sans";

    const variants = {
      default:
        "border-transparent bg-[var(--primary)] text-[var(--primary-foreground)]",
      destructive:
        "border-transparent bg-[var(--destructive)] text-[var(--destructive-foreground)]",
      info: "border-transparent bg-[var(--semantic-info)]/15 text-[var(--semantic-info)]",
      outline: "border-[var(--border)] text-[var(--foreground)]",
      secondary:
        "border-transparent bg-[var(--secondary)] text-[var(--secondary-foreground)]",
      success:
        "border-transparent bg-[var(--semantic-success)]/15 text-[var(--semantic-success)]",
      warning:
        "border-transparent bg-[var(--semantic-warning)]/15 text-[var(--semantic-warning)]",
    } as const;

    return `${base} ${variants[this.variant()]}`;
  });
}
