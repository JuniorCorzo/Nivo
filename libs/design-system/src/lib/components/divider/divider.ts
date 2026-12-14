import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
} from "@angular/core";

/** Layout axis for {@link DividerComponent}. */
export type DividerOrientation = "horizontal" | "vertical";
/** Stroke thickness preset for {@link DividerComponent}. */
export type DividerThickness = "thin" | "default" | "thick";
/** Contrast emphasis level for {@link DividerComponent}. */
export type DividerVariant = "default" | "strong" | "subtle";

const DIMENSIONS = {
  horizontal: {
    default: "h-[2px] w-full rounded-full",
    thick: "h-[3px] w-full rounded-full",
    thin: "h-[1px] w-full rounded-full",
  },
  vertical: {
    default: "w-[2px] h-6 rounded-full",
    thick: "w-[3px] h-6 rounded-full",
    thin: "w-[1px] h-6 rounded-full",
  },
} as const satisfies Record<
  DividerOrientation,
  Record<DividerThickness, string>
>;

const VARIANTS = {
  default: "bg-neutral-300 dark:bg-neutral-700",
  strong: "bg-neutral-400 dark:bg-neutral-600",
  subtle: "bg-[var(--border)]",
} as const satisfies Record<DividerVariant, string>;

/**
 * Visual separator line supporting horizontal and vertical layouts with configurable ARIA semantics.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    "[attr.aria-orientation]":
      "orientation() === 'vertical' ? 'vertical' : undefined",
    "[attr.role]": "role()",
    "[class]": "classes()",
  },
  selector: "nv-divider, nv-divisor",
  standalone: true,
  template: "",
})
export class DividerComponent {
  /** Axis along which the divider is drawn (`horizontal` or `vertical`). */
  readonly orientation = input<DividerOrientation>("horizontal");
  /** Visual thickness preset (`thin`, `default`, or `thick`). */
  readonly thickness = input<DividerThickness>("default");
  /** Color contrast level of the divider line. */
  readonly variant = input<DividerVariant>("default");
  /** When `true`, assigns `role="none"` so assistive tech ignores the divider; otherwise `role="separator"`. */
  readonly decorative = input<boolean>(true);
  /** Additional CSS utility classes appended to the host element. */
  readonly className = input<string>("", { alias: "class" });

  readonly role = computed(() => (this.decorative() ? "none" : "separator"));

  readonly classes = computed(() => {
    const base = "shrink-0 block";
    const variantClass = VARIANTS[this.variant()];
    const dimensionClass = DIMENSIONS[this.orientation()][this.thickness()];
    const customClass = this.className();

    return `${base} ${variantClass} ${dimensionClass} ${customClass}`.trim();
  });
}
