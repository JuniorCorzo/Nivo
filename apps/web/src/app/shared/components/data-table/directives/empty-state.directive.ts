import { Directive } from "@angular/core";

/**
 * Content-projection marker directive for supplying a custom empty-state template to `DataTableComponent`.
 */
@Directive({
  selector: "[emptyState]",
  standalone: true,
})
export class EmptyStateDirective {
  readonly isMarker = true;
}
