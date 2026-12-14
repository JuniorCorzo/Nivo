import { ChangeDetectionStrategy, Component } from "@angular/core";

/**
 * Primary heading slot rendered inside a {@link CardHeaderComponent}.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: "block font-semibold leading-none tracking-tight font-sans",
  },
  selector: "nv-card-title",
  standalone: true,
  template: `<ng-content />`,
})
export class CardTitleComponent {}
