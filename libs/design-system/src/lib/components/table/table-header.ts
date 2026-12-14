import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
} from "@angular/core";

/**
 * Styled `<thead>` section primitive for {@link TableComponent}.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    "[class]": "classes()",
  },
  selector: "thead[nv-table-header]",
  standalone: true,
  template: `<ng-content />`,
})
export class TableHeaderComponent {
  /** Additional CSS utility classes appended to the `<thead>` host. */
  readonly class = input<string>("");
  readonly classes = computed(() => {
    const base = "[&_tr]:border-b";
    return this.class() ? `${base} ${this.class()}` : base;
  });
}
