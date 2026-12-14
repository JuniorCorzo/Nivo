import { Component, inject, input } from "@angular/core";
import { AuthService } from "@core/services/auth-service";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideLogOut } from "@ng-icons/lucide";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";

/**
 * Sidebar action button that terminates the current user session via {@link AuthService.logout}.
 */
@Component({
  imports: [NgIcon],
  providers: [provideIcons({ lucideLogOut })],
  selector: "app-logout-button",
  styleUrl: "./logout-button.css",
  templateUrl: "./logout-button.html",
})
export class LogoutButton {
  /** Renders icon-only layout when the sidebar is collapsed. */
  readonly collapsed = input(false);
  protected logoutLabel = APP_TEXTS.sidebar.logout;
  private authService = inject(AuthService);

  onClick() {
    this.authService.logout();
  }
}
