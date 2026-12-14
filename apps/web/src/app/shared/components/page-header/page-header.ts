import { Location } from "@angular/common";
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
} from "@angular/core";
import { NavigationContextService } from "@core/services/navigation-context.service";
import { ParkingLotSelector } from "@features/parking/components/controls/parking-lot-selector/parking-lot-selector";
import { NgIcon, provideIcons } from "@ng-icons/core";
import {
  lucideArrowLeft,
  lucideBuilding2,
  lucideCar,
  lucideChevronLeft,
  lucideChevronRight,
  lucideCoins,
  lucideEdit,
  lucideHome,
  lucideLayers,
  lucideLayoutDashboard,
  lucideLayoutGrid,
  lucideParkingSquare,
  lucidePlus,
  lucideSettings,
  lucideSliders,
  lucideSquare,
  lucideSquareDashed,
  lucideTicket,
} from "@ng-icons/lucide";
import {
  BadgeComponent,
  DividerComponent,
  TypographyH1,
  TypographyMuted,
} from "@nivo-sass/design-system";

import { PageHeaderBreadcrumbsComponent } from "./components/page-header-breadcrumbs";
import { PageHeaderHistoryComponent } from "./components/page-header-history";
import { PageHeaderMobileBarComponent } from "./components/page-header-mobile-bar";
import { resolveBreadcrumbIcon } from "./page-header.types";
import type {
  PageHeaderBadgeVariant,
  PageHeaderBreadcrumbItem,
} from "./page-header.types";

export type {
  PageHeaderBadgeVariant,
  PageHeaderBreadcrumbItem,
} from "./page-header.types";

/**
 * Standard workspace page header displaying title, optional subtitle/badge, browser history controls,
 * route-derived breadcrumbs, and an optional active parking lot selector.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: "block w-full",
  },
  imports: [
    NgIcon,
    BadgeComponent,
    TypographyH1,
    TypographyMuted,
    PageHeaderHistoryComponent,
    PageHeaderBreadcrumbsComponent,
    PageHeaderMobileBarComponent,
    DividerComponent,
    ParkingLotSelector,
  ],
  providers: [
    provideIcons({
      lucideArrowLeft,
      lucideBuilding2,
      lucideCar,
      lucideChevronLeft,
      lucideChevronRight,
      lucideCoins,
      lucideEdit,
      lucideHome,
      lucideLayers,
      lucideLayoutDashboard,
      lucideLayoutGrid,
      lucideParkingSquare,
      lucidePlus,
      lucideSettings,
      lucideSliders,
      lucideSquare,
      lucideSquareDashed,
      lucideTicket,
    }),
  ],
  selector: "app-page-header",
  standalone: true,
  styleUrl: "./page-header.css",
  templateUrl: "./page-header.html",
})
export class PageHeaderComponent {
  private readonly location = inject(Location);
  private readonly navigationContextService = inject(NavigationContextService, {
    optional: true,
  });

  /** Primary page heading text. */
  readonly title = input<string>("");
  /** Displays the active parking lot selector dropdown when `true`. */
  readonly showParkingSelector = input<boolean>(false);
  /** Optional muted subtitle rendered below the page title. */
  readonly subtitle = input<string | null>(null);
  /** Optional status badge label rendered alongside the title. */
  readonly badge = input<string | null>(null);
  /** Visual variant applied to {@link badge}. */
  readonly badgeVariant = input<PageHeaderBadgeVariant>("info");
  /** Explicit breadcrumb trail overriding route-derived breadcrumbs from {@link NavigationContextService}. */
  readonly breadcrumbs = input<PageHeaderBreadcrumbItem[] | null>(null);
  /** Optional `@ng-icons` icon name rendered beside the title. */
  readonly icon = input<string | null>(null);
  /** Indicates whether the current page is a root workspace view. */
  readonly isRoot = input<boolean>(false);
  /** Shows browser back/forward navigation buttons when `true`. */
  readonly showHistoryButtons = input<boolean>(true);

  goBack(): void {
    this.location.back();
  }

  goForward(): void {
    this.location.forward();
  }

  readonly computedBreadcrumbs = computed<PageHeaderBreadcrumbItem[]>(() => {
    const explicitBreadcrumbs = this.breadcrumbs();
    if (explicitBreadcrumbs !== null) {
      // Ensure explicit breadcrumbs always start with Home
      const hasHome =
        explicitBreadcrumbs.length > 0 &&
        (explicitBreadcrumbs[0].label === "Home" ||
          explicitBreadcrumbs[0].url === "/app");

      const items = hasHome
        ? [...explicitBreadcrumbs]
        : [
            { icon: "lucideHome", label: "Home", url: "/app" },
            ...explicitBreadcrumbs,
          ];

      return items.map((item) => ({
        ...item,
        icon: resolveBreadcrumbIcon(item),
      }));
    }

    // Delegate to NavigationContextService — icons and labels come from route data
    return (
      this.navigationContextService?.breadcrumbs() ?? [
        { icon: "lucideHome", label: "Home", url: "/app" },
      ]
    );
  });

  readonly activeBreadcrumbs = this.computedBreadcrumbs;

  readonly currentMobilePath = computed<string>(() => {
    if (this.navigationContextService) {
      const p = this.navigationContextService.mobilePath();
      if (p) {
        return p;
      }
    }
    return (
      this.computedBreadcrumbs()
        .map((c) => c.label)
        .filter(Boolean)
        .join(" / ") || `Home / ${this.title()}`
    );
  });
}
