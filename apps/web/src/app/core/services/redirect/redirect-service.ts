import type { WritableSignal } from "@angular/core";
import { computed, Injectable, signal } from "@angular/core";
import type { ActivatedRouteSnapshot } from "@angular/router";

/**
 * Stores and consumes a single post-login redirect path captured by `authGuard`.
 */
@Injectable({
  providedIn: "root",
})
export class RedirectService {
  private redirectUrl: WritableSignal<string | null> = signal(null);
  /** Whether a pending post-login redirect URL is currently stored. */
  public hasRedirectUrl = computed(() => !!this.redirectUrl());

  /** Captures the path segments of an attempted route snapshot before redirecting to login. */
  saveRedirectUrl(route: ActivatedRouteSnapshot) {
    this.redirectUrl.set(route.url.map((segment) => segment.path).join("/"));
  }

  /** Returns and clears the stored post-login redirect URL, or `null` if none was saved. */
  getRedirectUrl(): string | null {
    const redirectUrlLocal = this.redirectUrl();
    this.redirectUrl.set(null);

    return redirectUrlLocal;
  }
}
