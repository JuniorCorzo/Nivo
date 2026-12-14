import { inject, Injectable } from "@angular/core";
import { HotToastService } from "@ngxpert/hot-toast";
import type { Observable } from "rxjs";

import type { ToastData, ToastObservableData } from "./toast";
import { ToastsComponent } from "./toast";

/**
 * Application-wide facade over `HotToastService` for displaying Nivo-styled toast notifications.
 */
@Injectable({
  providedIn: "root",
})
export class ToastService {
  private hotToastService = inject(HotToastService);

  /**
   * Displays a single toast notification using {@link ToastsComponent}.
   *
   * @param data - Toast title, message, and semantic type.
   */
  showToast(data: ToastData) {
    this.hotToastService.show(ToastsComponent, {
      data,
    });
  }

  /**
   * Displays a loading toast and updates it to the success or error payload when `observable$` emits or fails.
   *
   * @param observable$ - Source observable whose lifecycle drives the toast state.
   * @param data - Loading, success, and error toast payloads.
   */
  showObservableToast<T>(
    observable$: Observable<T>,
    data: ToastObservableData
  ) {
    const toastRef = this.hotToastService.show(ToastsComponent, {
      data: data.loading,
    });

    observable$.subscribe({
      error: () => {
        toastRef.data = data.error;
        toastRef.updateToast({ type: "blank" });
      },
      next: () => {
        toastRef.data = data.success;
        toastRef.updateToast({ type: "blank" });
      },
    });
  }
}
