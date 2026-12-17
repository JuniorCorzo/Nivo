import { DOCUMENT } from "@angular/common";
import {
  ApplicationRef,
  DestroyRef,
  Injectable,
  InjectionToken,
  inject,
  signal,
} from "@angular/core";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { SwUpdate } from "@angular/service-worker";
import { concat, filter, first, interval } from "rxjs";

const UPDATE_CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000;

export const PWA_RELOAD_FN = new InjectionToken<() => void>("PWA_RELOAD_FN", {
  factory: () => {
    const doc = inject(DOCUMENT);
    return () => {
      doc.defaultView?.location.reload();
    };
  },
  providedIn: "root",
});

@Injectable({
  providedIn: "root",
})
export class PwaUpdateService {
  private readonly swUpdate = inject(SwUpdate, { optional: true });
  private readonly appRef = inject(ApplicationRef);
  private readonly document = inject(DOCUMENT);
  private readonly destroyRef = inject(DestroyRef);
  private readonly reload = inject(PWA_RELOAD_FN);

  private readonly _updateAvailable = signal(false);
  private readonly _unrecoverableError = signal(false);

  readonly updateAvailable = this._updateAvailable.asReadonly();
  readonly unrecoverableError = this._unrecoverableError.asReadonly();

  constructor() {
    if (!this.swUpdate?.isEnabled) {
      return;
    }

    this.swUpdate.versionUpdates
      .pipe(
        filter((event) => event.type === "VERSION_READY"),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(() => {
        this._updateAvailable.set(true);
      });

    this.swUpdate.unrecoverable
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this._unrecoverableError.set(true);
      });

    const appIsStable$ = this.appRef.isStable.pipe(first((stable) => stable));
    concat(appIsStable$, interval(UPDATE_CHECK_INTERVAL_MS))
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        void this.checkForUpdate();
      });

    const handleVisibilityChange = (): void => {
      if (this.document.visibilityState === "visible") {
        void this.checkForUpdate();
      }
    };

    this.document.addEventListener("visibilitychange", handleVisibilityChange);
    this.destroyRef.onDestroy(() => {
      this.document.removeEventListener(
        "visibilitychange",
        handleVisibilityChange
      );
    });
  }

  async checkForUpdate(): Promise<boolean> {
    if (!this.swUpdate?.isEnabled) {
      return false;
    }

    try {
      return await this.swUpdate.checkForUpdate();
    } catch {
      return false;
    }
  }

  async activateUpdate(): Promise<void> {
    if (this.swUpdate?.isEnabled) {
      try {
        await this.swUpdate.activateUpdate();
      } catch {
        // Fallback to full reload even if activation fails
      }
    }
    this.reload();
  }

  dismissUpdate(): void {
    this._updateAvailable.set(false);
  }
}
