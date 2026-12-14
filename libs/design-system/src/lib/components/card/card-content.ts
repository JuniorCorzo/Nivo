import { ChangeDetectionStrategy, Component } from "@angular/core";

/**
 * Main padded body container for a {@link CardComponent}.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: "block p-5",
  },
  selector: "nv-card-content",
  standalone: true,
  template: `<ng-content />`,
})
export class CardContentComponent {}
