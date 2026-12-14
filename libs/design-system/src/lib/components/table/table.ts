import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
} from "@angular/core";

/**
 * Styled native `<table>` primitive for tabular data display.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    "[class]": "classes()",
  },
  selector: "table[nv-table]",
  standalone: true,
  template: `<ng-content />`,
})
export class TableComponent {
  /** Additional CSS utility classes appended to the `<table>` host. */
  readonly class = input<string>("");
  readonly classes = computed(() => {
    const base = "w-full caption-bottom text-sm text-[var(--foreground)]";
    return this.class() ? `${base} ${this.class()}` : base;
  });
}
