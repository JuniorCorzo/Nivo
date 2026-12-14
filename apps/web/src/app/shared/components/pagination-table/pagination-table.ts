import { Component, input } from "@angular/core";
import { NgIcon } from "@ng-icons/core";

/**
 * Stateless pagination footer displaying visible item counts and previous/next page triggers.
 */
@Component({
  imports: [NgIcon],
  selector: "app-pagination-table",
  styleUrl: "./pagination-table.css",
  templateUrl: "./pagination-table.html",
})
export class PaginationTable {
  /** Number of items currently shown on the active page. */
  currentItems = input.required<number>();
  /** Total item count across all pages. */
  countItems = input.required<number>();
  /** One-based index of the current page. */
  currentPage = input.required<number>();
  /** Total number of available pages. */
  countPages = input.required<number>();

  /** Whether navigating to a previous page is enabled. */
  getCanPreviousPage = input.required<boolean>();
  /** Callback invoked when the user clicks the previous-page button. */
  previousPage = input.required<() => void>();

  /** Whether navigating to a next page is enabled. */
  getCanNextPage = input.required<boolean>();
  /** Callback invoked when the user clicks the next-page button. */
  nextPage = input.required<() => void>();
}
