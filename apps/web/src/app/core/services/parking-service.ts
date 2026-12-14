import { HttpClient, HttpContext } from "@angular/common/http";
import { inject, Injectable, signal } from "@angular/core";
import { ApiConfiguration } from "@core/api/generated/api-configuration";
import type {
  ResponseListParkingLotListItemResponse,
  ResponseParkingLotsResponse,
} from "@core/api/generated/models";
import { ParkingLotsService } from "@core/api/generated/services/parking-lots.service";
import { AUTHORIZED } from "@core/http/context/auth.token";
import {
  mapListItemToUpsertParkingLotsModel,
  mapToParkingLotListItemModel,
  mapToParkingLotsModel,
  mapToUpsertParkingLotsRequest,
} from "@core/mappers/parking.mapper";
import type { ParkingTelemetryModel } from "@core/models/parking-telemetry.model";
import type {
  ParkingLotListItemModel,
  ParkingLotsModel,
  UpsertParkingLotsModel,
} from "@core/models/parking.model";
import type { SlotDistribution } from "@core/type/slot-distribution.type";
import type { Observable } from "rxjs";
import { map, tap } from "rxjs/operators";

/**
 * Signal-backed CRUD and telemetry service for managing tenant parking lots and their slot groups.
 */
@Injectable({
  providedIn: "root",
})
export class ParkingService {
  private _parkingLots = signal<ParkingLotListItemModel[]>([]);
  public parkingLots = this._parkingLots.asReadonly();

  private readonly parkingLotsService = inject(ParkingLotsService);
  private readonly http = inject(HttpClient);
  private readonly config = inject(ApiConfiguration);

  private static httpContext() {
    const context = new HttpContext();
    context.set(AUTHORIZED, true);
    return context;
  }

  constructor() {
    this.updateState();
  }

  /** Re-fetches the parking lot list and updates the {@link parkingLots} signal. */
  public refresh(): void {
    this.updateState();
  }

  private updateState() {
    this.getAll().subscribe({
      error: (err: unknown) => {
        void err;
      },
      next: (parkingLotsResponse) => {
        this._parkingLots.set(parkingLotsResponse);
      },
    });
  }

  /**
   * Get all parking lots
   */
  getAll(): Observable<ParkingLotListItemModel[]> {
    return this.parkingLotsService
      .listParkingLots({}, ParkingService.httpContext())
      .pipe(
        map((response: ResponseListParkingLotListItemResponse) =>
          (response.data ?? []).map((item) =>
            mapToParkingLotListItemModel(item)
          )
        )
      );
  }

  /**
   * Get a parking lot by ID
   * Note: API doesn't have a direct endpoint, so we filter from the list
   */
  getById(id: string): Observable<ParkingLotListItemModel> {
    return this.getAll().pipe(
      map((parkingLots) => {
        const parking = parkingLots.find((p) => p.id === id);
        if (!parking) {
          throw new Error(`Parking lot with ID ${id} not found`);
        }
        return parking;
      })
    );
  }

  /**
   * Create a new parking lot
   */
  create(model: UpsertParkingLotsModel): Observable<ParkingLotsModel> {
    const request = mapToUpsertParkingLotsRequest(model);

    return this.parkingLotsService
      .createParkingLots({ body: request }, ParkingService.httpContext())
      .pipe(
        map((response: ResponseParkingLotsResponse) =>
          mapToParkingLotsModel(response.data)
        ),
        tap(() => this.updateState())
      );
  }

  /**
   * Update an existing parking lot
   */
  update(model: UpsertParkingLotsModel): Observable<ParkingLotsModel> {
    const request = mapToUpsertParkingLotsRequest(model);

    return this.parkingLotsService
      .updateParkingLots({ body: request }, ParkingService.httpContext())
      .pipe(
        map((response: ResponseParkingLotsResponse) =>
          mapToParkingLotsModel(response.data)
        ),
        tap(() => this.updateState())
      );
  }

  /** Deletes a slot group matching the given prefix, zone, and slot type within a parking lot. */
  deleteSlotGroup(parkingId: string, slot: SlotDistribution): Observable<void> {
    return this.parkingLotsService
      .deleteSlotGroup(
        {
          parkingId,
          prefix: slot.prefix || undefined,
          slotType: slot.type,
          zone: slot.zone || undefined,
        },
        ParkingService.httpContext()
      )
      .pipe(
        tap(() => this.updateState()),
        map(() => {
          // void return
        })
      );
  }

  /**
   * Delete a parking lot by ID
   */
  delete(id: string): Observable<void> {
    return this.parkingLotsService
      .deleteParkingLot({ parkingId: id }, ParkingService.httpContext())
      .pipe(
        tap(() => this.updateState()),
        map(() => {
          // void return
        })
      );
  }

  /** Loads a parking lot by ID and maps it into an editable {@link UpsertParkingLotsModel}. */
  getUpsertById(id: string): Observable<UpsertParkingLotsModel> {
    return this.getById(id).pipe(
      map((parking) => mapListItemToUpsertParkingLotsModel(parking))
    );
  }

  /**
   * Get real-time operational telemetry for a parking facility
   */
  getTelemetry(parkingId: string): Observable<ParkingTelemetryModel> {
    let { rootUrl } = this.config;
    while (rootUrl.endsWith("/")) {
      rootUrl = rootUrl.slice(0, -1);
    }
    return this.http
      .get<{ data: ParkingTelemetryModel }>(
        `${rootUrl}/parking-lots/${parkingId}/telemetry`,
        {
          context: ParkingService.httpContext(),
        }
      )
      .pipe(map((res) => res.data));
  }
}
