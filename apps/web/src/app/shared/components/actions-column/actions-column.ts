import {
  ChangeDetectionStrategy,
  Component,
  inject,
  input,
  output,
} from "@angular/core";
import { Router } from "@angular/router";
import { ActiveParkingService } from "@core/services/active-parking.service";
import { NgIcon, provideIcons } from "@ng-icons/core";
import {
  lucideEye,
  lucidePencil,
  lucideTicket,
  lucideTrash2,
} from "@ng-icons/lucide";
import { ButtonComponent } from "@nivo-sass/design-system";
import { APP_ROUTES } from "@shared/constants/app-routes.constant";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";

/**
 * Row action buttons rendered in the parking lots table (view tickets, open details, edit, delete).
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgIcon, ButtonComponent],
  providers: [
    provideIcons({ lucideEye, lucidePencil, lucideTicket, lucideTrash2 }),
  ],
  selector: "app-actions-column",
  styleUrl: "./actions-column.css",
  templateUrl: "./actions-column.html",
})
export class ActionsColumn {
  private readonly router = inject(Router);
  private readonly activeParkingService = inject(ActiveParkingService);

  readonly texts = APP_TEXTS.parking.actions;

  /** Identifier of the parking lot represented by the current table row. */
  readonly parkingId = input.required<string>();
  /** Emits the parking lot ID when the user clicks the delete action. */
  readonly deleteClick = output<string>();

  onViewTickets(): void {
    this.router.navigate([APP_ROUTES.app.parkingLotTickets(this.parkingId())]);
  }

  onViewDetails(): void {
    this.activeParkingService.setActiveParkingId(this.parkingId());
    this.router.navigate([APP_ROUTES.app.parkingLots]);
  }

  onEdit(): void {
    this.router.navigate([APP_ROUTES.app.editParkingLots(this.parkingId())]);
  }

  onDelete(): void {
    this.deleteClick.emit(this.parkingId());
  }
}
