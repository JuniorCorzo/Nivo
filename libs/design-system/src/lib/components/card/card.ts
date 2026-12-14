import { ChangeDetectionStrategy, Component } from "@angular/core";

/**
 * Surface container that groups related content with a border, background, and subtle elevation.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class:
      "block rounded-lg border border-[var(--border)] bg-[var(--card)] text-[var(--card-foreground)] shadow-sm font-sans",
  },
  selector: "nv-card",
  standalone: true,
  template: `<ng-content />`,
})
export class CardComponent {}
