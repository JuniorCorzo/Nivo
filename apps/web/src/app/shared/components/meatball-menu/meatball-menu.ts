import type { ConnectedPosition } from "@angular/cdk/overlay";
import { OverlayModule } from "@angular/cdk/overlay";
import {
  ChangeDetectionStrategy,
  Component,
  HostListener,
  input,
  signal,
} from "@angular/core";
import { NgIcon, provideIcons } from "@ng-icons/core";
import { lucideEllipsis } from "@ng-icons/lucide";
import { ButtonComponent } from "@nivo-sass/design-system";

/** Action entry rendered inside a {@link MeatballMenu} dropdown overlay. */
export interface MeatballMenuItem {
  label: string;
  icon?: string;
  variant?: "default" | "destructive";
  action?: () => void;
  disabled?: boolean;
}

/**
 * Overflow ellipsis button that opens a CDK-connected dropdown menu of contextual row or header actions.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: "inline-flex" },
  imports: [OverlayModule, ButtonComponent, NgIcon],
  providers: [provideIcons({ lucideEllipsis })],
  selector: "app-meatball-menu",
  styleUrl: "./meatball-menu.css",
  templateUrl: "./meatball-menu.html",
})
export class MeatballMenu {
  /** Menu items rendered inside the dropdown overlay. */
  readonly items = input<MeatballMenuItem[]>();
  /** Visual variant forwarded to the trigger `ButtonComponent`. */
  readonly variant = input<"default" | "secondary" | "outline" | "ghost">(
    "outline"
  );
  /** Size preset forwarded to the trigger `ButtonComponent`. */
  readonly size = input<"sm" | "md" | "lg" | "icon">("icon");
  /** Accessible label assigned to the trigger button. */
  readonly ariaLabel = input<string>("Más opciones");

  readonly isOpen = signal(false);

  readonly overlayPositions: ConnectedPosition[] = [
    {
      offsetY: 4,
      originX: "end",
      originY: "bottom",
      overlayX: "end",
      overlayY: "top",
    },
    {
      offsetY: -4,
      originX: "end",
      originY: "top",
      overlayX: "end",
      overlayY: "bottom",
    },
    {
      offsetY: 4,
      originX: "start",
      originY: "bottom",
      overlayX: "start",
      overlayY: "top",
    },
    {
      offsetY: -4,
      originX: "start",
      originY: "top",
      overlayX: "start",
      overlayY: "bottom",
    },
  ];

  toggle(): void {
    this.isOpen.update((open) => !open);
  }

  open(): void {
    this.isOpen.set(true);
  }

  close(): void {
    this.isOpen.set(false);
  }

  onItemClick(item: MeatballMenuItem): void {
    if (item.disabled) {
      return;
    }
    item.action?.();
    this.close();
  }

  @HostListener("window:keydown", ["$event"])
  onKeyDown(event: KeyboardEvent): void {
    if (event.key === "Escape" && this.isOpen()) {
      this.close();
    }
  }
}
