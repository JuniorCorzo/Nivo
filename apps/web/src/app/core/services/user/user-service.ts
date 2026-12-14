import { inject, Injectable, signal } from "@angular/core";
import { UsersService } from "@core/api/generated/services";
import { mapToUserModel } from "@core/mappers/user.mapper";
import type { UserModel } from "@core/models/user.model";
import type { Role } from "@core/type/role.type";
import { catchError, map, of, shareReplay, tap } from "rxjs";
import type { Observable } from "rxjs";

/**
 * Manages the authenticated user profile and tenant user administration (listing, invitations, role changes, deactivation).
 * Deduplicates concurrent `getCurrentUser` requests and guards against stale responses across session transitions.
 */
@Injectable({
  providedIn: "root",
})
export class UserService {
  private currentUserSignal = signal<UserModel | null>(null);
  public currentUser = this.currentUserSignal.asReadonly();

  private currentUserRequest$: Observable<UserModel | null> | null = null;
  private userGeneration = 0;

  private usersSignal = signal<UserModel[]>([]);
  public users = this.usersSignal.asReadonly();

  private usersService = inject(UsersService);

  /** Clears cached current-user and tenant user list state and invalidates any in-flight profile request. */
  public clearCurrentUser(): void {
    this.userGeneration += 1;
    this.currentUserSignal.set(null);
    this.currentUserRequest$ = null;
    this.usersSignal.set([]);
  }

  /** Loads and caches the authenticated user profile, replaying the shared request to concurrent subscribers. */
  public loadCurrentUser(): Observable<UserModel | null> {
    if (this.currentUserSignal() !== null) {
      return of(this.currentUserSignal());
    }

    if (!this.currentUserRequest$) {
      const requestGeneration = this.userGeneration;
      this.currentUserRequest$ = this.usersService.getCurrentUser().pipe(
        map((response) =>
          response.data ? mapToUserModel(response.data) : null
        ),
        tap((user) => {
          if (this.userGeneration === requestGeneration) {
            this.currentUserSignal.set(user);
          }
        }),
        catchError(() => {
          if (this.userGeneration === requestGeneration) {
            this.currentUserSignal.set(null);
            this.currentUserRequest$ = null;
          }
          return of(null);
        }),
        shareReplay(1)
      );
    }

    return this.currentUserRequest$;
  }

  /** Fetches all users belonging to the current tenant and updates the {@link users} signal. */
  public listUsers(): Observable<UserModel[]> {
    return this.usersService.getUsers().pipe(
      map((response) => (response.data ?? []).map(mapToUserModel)),
      tap((users) => this.usersSignal.set(users))
    );
  }

  /** Sends a tenant invitation email assigning the specified `role`. */
  public inviteUser(
    email: string,
    role: Role,
    _fullName?: string
  ): Observable<unknown> {
    const tenantId = this.currentUser()?.tenant?.id ?? "";
    const inviteBy = this.currentUser()?.id ?? "";
    return this.usersService.inviteUserWithRol({
      body: {
        email,
        inviteBy,
        role,
        tenantId,
      },
    });
  }

  /** Updates a tenant user's RBAC role and replaces the updated record in {@link users}. */
  public modifyRole(userId: string, role: Role): Observable<UserModel> {
    const tenantId = this.currentUser()?.tenant?.id ?? "";
    return this.usersService
      .modifyRol({
        body: {
          newRole: role,
          tenantId,
          userId,
        },
      })
      .pipe(
        map((response) => mapToUserModel(response.data)),
        tap((updatedUser) => {
          this.usersSignal.update((users) =>
            users.map((u) => (u.id === userId ? updatedUser : u))
          );
        })
      );
  }

  /** Deactivates a tenant user and removes them from the reactive {@link users} list. */
  public deactivateUser(userId: string): Observable<void> {
    const tenantId = this.currentUser()?.tenant?.id ?? "";
    const deactivatedBy = this.currentUser()?.id ?? "";
    return this.usersService
      .deactivateUser({
        body: {
          deactivatedBy,
          tenantId,
          userId,
        },
      })
      .pipe(
        tap(() => {
          this.usersSignal.update((users) =>
            users.filter((u) => u.id !== userId)
          );
        }),
        map(() => {
          // void
        })
      );
  }
}
