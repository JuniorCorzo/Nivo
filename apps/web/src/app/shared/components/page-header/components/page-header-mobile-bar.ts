import {
  ChangeDetectionStrategy,
  Component,
  input,
  output,
} from "@angular/core";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideChevronLeft } from "@ng-icons/lucide";
import { BadgeComponent, ButtonComponent } from "@nivo-sass/design-system";

import type { PageHeaderBadgeVariant } from "../page-header.types";

/**
 * Compact mobile header bar showing a back button, truncated path string, and optional status badge.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class:
      "page-header-mobile flex items-center justify-between gap-2 @2xl:hidden",
  },
  imports: [BadgeComponent, ButtonComponent, NgIcon],
  providers: [
    provideIcons({
      lucideChevronLeft,
    }),
  ],
  selector: "app-page-header-mobile-bar",
  standalone: true,
  templateUrl: "./page-header-mobile-bar.html",
})
export class PageHeaderMobileBarComponent {
  /** Hides the back navigation button when the user is on a root page. */
  readonly isRoot = input<boolean>(false);
  /** Slash-delimited breadcrumb path string rendered on small viewports. */
  readonly mobilePath = input.required<string>();
  /** Optional status badge text displayed at the trailing edge. */
  readonly badge = input<string | null>(null);
  /** Visual variant applied to {@link badge}. */
  readonly badgeVariant = input<PageHeaderBadgeVariant>("info");

  /** Emits when the mobile back button is clicked. */
  readonly back = output();
}
