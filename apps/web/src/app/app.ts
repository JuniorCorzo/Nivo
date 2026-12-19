import { ChangeDetectionStrategy, Component } from "@angular/core";
import { RouterOutlet } from "@angular/router";
import { PwaStatusBannerComponent } from "@shared/components/pwa-status-banner/pwa-status-banner";

@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, PwaStatusBannerComponent],
  selector: "app-root",
  template: `
    <router-outlet />
    <app-pwa-status-banner />
  `,
})
export class App {
  protected readonly title = "web";
}
