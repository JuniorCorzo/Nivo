import type { ElementRef, OnDestroy } from "@angular/core";
import { afterNextRender, Component, output, viewChild } from "@angular/core";
import { ButtonComponent } from "@nivo-sass/design-system";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";

/**
 * Confirmation modal using a native `<dialog>` element to confirm permanent deletion of a parking lot.
 */
@Component({
  imports: [ButtonComponent],
  selector: "app-delete-parking-modal",
  standalone: true,
  styleUrl: "./delete-parking-modal.css",
  templateUrl: "./delete-parking-modal.html",
})
export class DeleteParkingModal implements OnDestroy {
  protected readonly LABELS = APP_TEXTS.parking.confirmations.delete;
  protected readonly titleId = "delete-parking-title";
  protected readonly descriptionId = "delete-parking-description";

  /** Emits when the user confirms parking lot deletion. */
  readonly confirm = output();
  /** Emits when the user cancels via button, Escape key, or backdrop click. */
  readonly modalCancel = output();

  private readonly dialog = viewChild<ElementRef<HTMLDialogElement>>("dialog");

  constructor() {
    afterNextRender(() => {
      this.dialog()?.nativeElement.showModal();
    });
  }

  protected onCancel(event: Event): void {
    event.preventDefault();
    this.modalCancel.emit();
  }

  protected onBackdropClick(event: MouseEvent): void {
    if (event.target === this.dialog()?.nativeElement) {
      this.modalCancel.emit();
    }
  }

  ngOnDestroy(): void {
    const dialog = this.dialog()?.nativeElement;
    if (dialog?.open) {
      dialog.close();
    }
  }
}
