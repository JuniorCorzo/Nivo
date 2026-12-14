import { Pipe } from "@angular/core";
import type { PipeTransform } from "@angular/core";
import type { PlateCountry } from "@core/models/ticket.model";
import { formatPlate } from "@shared/utils/plate.utils";
import type { FormatPlateOptions } from "@shared/utils/plate.utils";

/**
 * Standalone Angular pipe that formats raw license plate strings for display using {@link formatPlate}.
 */
@Pipe({
  name: "appPlateFormat",
  standalone: true,
})
export class PlateFormatPipe implements PipeTransform {
  /** Formats a raw license plate according to country rules or unplated fallback. */
  transform(
    plate?: string | null,
    countryOrOptions?: PlateCountry | "AUTO" | FormatPlateOptions | null,
    isUnplated?: boolean
  ): string {
    void this;
    return formatPlate(plate, countryOrOptions, isUnplated);
  }
}
