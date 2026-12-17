import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
} from "@angular/core";
import type { PwaBannerKind } from "@core/models/pwa.model";
import { NetworkStatusService } from "@core/services/network-status.service";
import { PwaInstallService } from "@core/services/pwa-install.service";
import { PwaUpdateService } from "@core/services/pwa-update.service";
import { NgIcon, provideIcons } from "@ng-icons/core";
import {
  lucideAlertTriangle,
  lucideDownload,
  lucideRefreshCw,
  lucideWifiOff,
  lucideX,
} from "@ng-icons/lucide";
import { ButtonComponent } from "@nivo-sass/design-system";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";

@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgIcon, ButtonComponent],
  providers: [
    provideIcons({
      lucideAlertTriangle,
      lucideDownload,
      lucideRefreshCw,
      lucideWifiOff,
      lucideX,
    }),
  ],
  selector: "app-pwa-status-banner",
  templateUrl: "./pwa-status-banner.html",
})
export class PwaStatusBannerComponent {
  private readonly networkStatus = inject(NetworkStatusService);
  private readonly pwaUpdate = inject(PwaUpdateService);
  private readonly pwaInstall = inject(PwaInstallService);

  protected readonly texts = APP_TEXTS.pwa;

  protected readonly activeBanner = computed<PwaBannerKind>(() => {
    if (!this.networkStatus.isOnline()) {
      return "offline";
    }
    if (this.pwaUpdate.unrecoverableError()) {
      return "unrecoverable";
    }
    if (this.pwaUpdate.updateAvailable()) {
      return "update";
    }
    if (this.pwaInstall.shouldShowPrompt()) {
      return "install";
    }
    return null;
  });

  protected onActivateUpdate(): void {
    void this.pwaUpdate.activateUpdate();
  }

  protected onDismissUpdate(): void {
    this.pwaUpdate.dismissUpdate();
  }

  protected onPromptInstall(): void {
    void this.pwaInstall.promptInstall();
  }

  protected onDismissInstall(): void {
    this.pwaInstall.dismissPrompt();
  }
}
