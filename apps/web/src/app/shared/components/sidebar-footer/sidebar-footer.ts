import type { ConnectedPosition } from "@angular/cdk/overlay";
import { OverlayModule } from "@angular/cdk/overlay";
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  HostListener,
  inject,
  input,
  signal,
} from "@angular/core";
import { Router, RouterLink } from "@angular/router";
import type { ParkingLotListItemModel } from "@core/models/parking.model";
import { ActiveParkingService } from "@core/services/active-parking.service";
import { ParkingService } from "@core/services/parking-service";
import { NgIcon, provideIcons } from "@ng-icons/core";
import {
  lucideBuilding2,
  lucideCheck,
  lucideChevronsUpDown,
  lucideSettings,
} from "@ng-icons/lucide";
import { APP_ROUTES } from "@shared/constants/app-routes.constant";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";

import { UserMenu } from "../user-menu/user-menu";

const SEDE_SWITCHER_OVERLAY_POSITIONS: ConnectedPosition[] = [
  {
    offsetY: -8,
    originX: "start",
    originY: "top",
    overlayX: "start",
    overlayY: "bottom",
  },
  {
    offsetY: -8,
    originX: "end",
    originY: "top",
    overlayX: "end",
    overlayY: "bottom",
  },
  {
    offsetX: 8,
    originX: "end",
    originY: "center",
    overlayX: "start",
    overlayY: "center",
  },
  {
    offsetY: 8,
    originX: "start",
    originY: "bottom",
    overlayX: "start",
    overlayY: "top",
  },
];

const isStringAddress = (addr: unknown): addr is string =>
  typeof addr === "string";

/**
 * Sidebar footer containing the active parking lot ("sede") switcher overlay and the {@link UserMenu}.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, OverlayModule, NgIcon, UserMenu],
  providers: [
    provideIcons({
      lucideBuilding2,
      lucideCheck,
      lucideChevronsUpDown,
      lucideSettings,
    }),
  ],
  selector: "app-sidebar-footer",
  styleUrl: "./sidebar-footer.css",
  templateUrl: "./sidebar-footer.html",
})
export class SidebarFooter {
  /** Renders a compact icon-only switcher when the desktop sidebar is collapsed. */
  readonly collapsed = input(false);
  readonly isOpen = signal(false);

  protected readonly texts = APP_TEXTS.sidebar.sedeSwitcher;

  private readonly router = inject(Router);
  private readonly activeParkingService = inject(ActiveParkingService, {
    optional: true,
  });
  private readonly parkingService = inject(ParkingService, {
    optional: true,
  });

  readonly parkingLotsUrl = APP_ROUTES.app.parkingLots;
  readonly overlayPositions = SEDE_SWITCHER_OVERLAY_POSITIONS;

  readonly parkingLots = computed<ParkingLotListItemModel[]>(
    () => this.parkingService?.parkingLots?.() ?? []
  );

  readonly activeParkingLot = computed(
    () => this.activeParkingService?.activeParkingLot?.() ?? null
  );

  readonly activeParkingName = computed(
    () =>
      this.activeParkingLot()?.name ??
      this.activeParkingService?.activeParkingName?.() ??
      ""
  );

  readonly capacityLabel = computed(() => {
    const lot = this.activeParkingLot();
    return lot
      ? this.texts.plazasCapacity(lot.totalCapacity ?? 0)
      : this.texts.noSede;
  });

  formatAddress(lot: ParkingLotListItemModel): string {
    if (!lot) {
      return "";
    }
    if (isStringAddress(lot.address)) {
      return lot.address;
    }
    if (lot.address) {
      const parts = [lot.address.street, lot.address.city].filter(Boolean);
      if (parts.length > 0) {
        return parts.join(", ");
      }
    }
    return this.texts.plazasCapacity(lot.totalCapacity ?? 0);
  }

  toggleOpen(): void {
    this.isOpen.update((v) => !v);
  }

  close(): void {
    this.isOpen.set(false);
  }

  selectParkingLot(lot: ParkingLotListItemModel): void {
    this.activeParkingService?.setActiveParking(lot);
    this.close();

    const [currentUrl] = this.router.url.split("?", 1);
    const match = currentUrl?.match(
      /^\/app\/parking-lots\/(?<lotId>[^/]+)(?<subPath>\/.*)?$/u
    );
    if (match?.groups?.["lotId"] && match.groups["lotId"] !== "create") {
      const subPath = match.groups["subPath"] ?? "";
      void this.router.navigateByUrl(`/app/parking-lots/${lot.id}${subPath}`);
    }
  }

  @HostListener("window:keydown", ["$event"])
  protected onKeydown(event: KeyboardEvent): void {
    if (event.key === "Escape" && this.isOpen()) {
      this.close();
    }
  }
}
