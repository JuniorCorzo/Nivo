import { DOCUMENT } from "@angular/common";
import { DestroyRef, Injectable, inject, signal } from "@angular/core";

@Injectable({
  providedIn: "root",
})
export class NetworkStatusService {
  private readonly document = inject(DOCUMENT);
  private readonly destroyRef = inject(DestroyRef);

  private readonly _isOnline = signal<boolean>(this.readNavigatorOnline());
  readonly isOnline = this._isOnline.asReadonly();

  constructor() {
    const win = this.document.defaultView;
    if (!win) {
      return;
    }

    const handleOnline = (): void => {
      this._isOnline.set(true);
    };
    const handleOffline = (): void => {
      this._isOnline.set(false);
    };

    win.addEventListener("online", handleOnline);
    win.addEventListener("offline", handleOffline);

    this.destroyRef.onDestroy(() => {
      win.removeEventListener("online", handleOnline);
      win.removeEventListener("offline", handleOffline);
    });
  }

  private readNavigatorOnline(): boolean {
    const nav = this.document.defaultView?.navigator;
    return nav ? nav.onLine : true;
  }
}
