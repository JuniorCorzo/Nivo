import { ChangeDetectionStrategy, Component } from "@angular/core";
import { NgIcon, provideIcons } from "@ng-icons/core";
import {
  lucideCalendar,
  lucideFileText,
  lucideMail,
  lucideShieldCheck,
} from "@ng-icons/lucide";
import {
  TypographyH1,
  TypographyH2,
  TypographyP,
} from "@nivo-sass/design-system";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";

@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgIcon, TypographyH1, TypographyH2, TypographyP],
  providers: [
    provideIcons({
      lucideCalendar,
      lucideFileText,
      lucideMail,
      lucideShieldCheck,
    }),
  ],
  selector: "app-privacy-policy-page",
  standalone: true,
  templateUrl: "./privacy-policy-page.html",
})
export class PrivacyPolicyPageComponent {
  protected readonly document = APP_TEXTS.legal.privacyPolicy;
}
