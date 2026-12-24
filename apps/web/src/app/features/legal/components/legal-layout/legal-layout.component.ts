import { ChangeDetectionStrategy, Component } from "@angular/core";
import { RouterLink, RouterOutlet } from "@angular/router";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideArrowLeft } from "@ng-icons/lucide";
import { APP_ROUTES } from "@shared/constants/app-routes.constant";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";

@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, RouterOutlet, NgIcon],
  providers: [
    provideIcons({
      lucideArrowLeft,
    }),
  ],
  selector: "app-legal-layout",
  standalone: true,
  templateUrl: "./legal-layout.component.html",
})
export class LegalLayoutComponent {
  protected readonly privacyRoute = APP_ROUTES.legal.privacyPolicy;
  protected readonly texts = APP_TEXTS.legal.layout;
}
