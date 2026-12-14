import { ChangeDetectionStrategy, Component } from "@angular/core";

/**
 * Top section of a {@link CardComponent} that arranges title and description elements vertically.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: "flex flex-col space-y-1.5 p-6",
  },
  selector: "nv-card-header",
  standalone: true,
  template: `<ng-content />`,
})
export class CardHeaderComponent {}
