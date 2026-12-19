import { DOCUMENT } from "@angular/common";
import {
  DestroyRef,
  Injectable,
  computed,
  inject,
  signal,
} from "@angular/core";
import type {
  BeforeInstallPromptEvent,
  PwaInstallOutcome,
} from "@core/models/pwa.model";

export const PWA_INSTALL_DISMISSED_KEY = "nivo:pwa-install-dismissed";

@Injectable({
  providedIn: "root",
})
export class PwaInstallService {
  private readonly document = inject(DOCUMENT);
  private readonly destroyRef = inject(DestroyRef);

  private deferredPrompt: BeforeInstallPromptEvent | null = null;

  private readonly _canInstall = signal(false);
  private readonly _isInstalled = signal(this.detectStandaloneMode());
  private readonly _isDismissed = signal(this.readDismissedState());

  readonly canInstall = this._canInstall.asReadonly();
  readonly isInstalled = this._isInstalled.asReadonly();
  readonly isDismissed = this._isDismissed.asReadonly();
  readonly shouldShowPrompt = computed(
    () => this._canInstall() && !this._isInstalled() && !this._isDismissed()
  );

  constructor() {
    const win = this.document.defaultView;
    if (!win) {
      return;
    }

    const handleBeforeInstallPrompt = (event: Event): void => {
      event.preventDefault();
      /* SAFETY: The browser dispatches BeforeInstallPromptEvent for beforeinstallprompt */
      this.deferredPrompt = event as BeforeInstallPromptEvent;
      this._canInstall.set(true);
    };

    const handleAppInstalled = (): void => {
      this.deferredPrompt = null;
      this._canInstall.set(false);
      this._isInstalled.set(true);
    };

    win.addEventListener("beforeinstallprompt", handleBeforeInstallPrompt);
    win.addEventListener("appinstalled", handleAppInstalled);

    this.destroyRef.onDestroy(() => {
      win.removeEventListener("beforeinstallprompt", handleBeforeInstallPrompt);
      win.removeEventListener("appinstalled", handleAppInstalled);
    });
  }

  async promptInstall(): Promise<PwaInstallOutcome> {
    if (!this.deferredPrompt) {
      return "unavailable";
    }

    const promptEvent = this.deferredPrompt;
    this.deferredPrompt = null;
    this._canInstall.set(false);

    try {
      await promptEvent.prompt();
      const choice = await promptEvent.userChoice;
      return choice.outcome;
    } catch {
      return "unavailable";
    }
  }

  dismissPrompt(): void {
    this._isDismissed.set(true);
    this.persistDismissedState();
  }

  private detectStandaloneMode(): boolean {
    const win = this.document.defaultView;
    if (!win?.matchMedia) {
      return false;
    }
    return win.matchMedia("(display-mode: standalone)").matches;
  }

  private readDismissedState(): boolean {
    try {
      return (
        this.document.defaultView?.localStorage.getItem(
          PWA_INSTALL_DISMISSED_KEY
        ) === "true"
      );
    } catch {
      return false;
    }
  }

  private persistDismissedState(): void {
    try {
      this.document.defaultView?.localStorage.setItem(
        PWA_INSTALL_DISMISSED_KEY,
        "true"
      );
    } catch {
      // Ignore storage quota or private mode restrictions
    }
  }
}
