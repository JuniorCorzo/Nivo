import { HttpClient } from "@angular/common/http";
import { computed, inject, Injectable, signal } from "@angular/core";

import type { ColombiaUbicationsModel } from "../models/colombia-ubications.model";

/**
 * Loads static Colombian departments and municipalities from `/assets/data/colombia.json` for address forms.
 */
@Injectable({
  providedIn: "root",
})
export class ColombiaService {
  private httpClient = inject(HttpClient);
  private colombiaUbication = signal<ColombiaUbicationsModel[]>([]);
  /** Signal emitting all available Colombian department names. */
  public departaments = computed(() =>
    this.colombiaUbication().map(({ department }) => department)
  );

  constructor() {
    this.initColombiaUbication();
  }

  private initColombiaUbication() {
    this.httpClient
      .get<ColombiaUbicationsModel[]>("/assets/data/colombia.json")
      .subscribe((colombiaUbications) => {
        this.colombiaUbication.set(colombiaUbications);
      });
  }

  /** Returns the list of cities belonging to the specified `departmentName`, or an empty array if not found. */
  public getCitiesByDepartmentName(departmentName: string): string[] {
    return (
      this.colombiaUbication().find(
        ({ department }) => department === departmentName
      )?.cities ?? []
    );
  }
}
