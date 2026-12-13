import { Component, signal } from "@angular/core";
import type { ComponentFixture } from "@angular/core/testing";
import { TestBed } from "@angular/core/testing";
import type { VehicleType } from "@core/models/rate.model";
import type { PlateCountry } from "@core/models/ticket.model";

import { PlateMaskDirective } from "./plate-mask";

@Component({
  imports: [PlateMaskDirective],
  standalone: true,
  template: `
    <input
      #inputRef
      id="test-plate"
      appPlateMask
      [country]="country()"
      [vehicleType]="vehicleType()"
      (countryChange)="onCountryChange($event)"
      (rawPlateChange)="onRawPlateChange($event)"
    />
  `,
})
class TestHostComponent {
  readonly country = signal<PlateCountry | "AUTO">("CO");
  readonly vehicleType = signal<VehicleType>("CAR");
  readonly detectedCountry = signal<PlateCountry | null>(null);
  readonly rawPlate = signal<string>("");

  onCountryChange(c: PlateCountry): void {
    this.detectedCountry.set(c);
  }

  onRawPlateChange(raw: string): void {
    this.rawPlate.set(raw);
  }
}

describe("PlateMaskDirective", () => {
  let fixture: ComponentFixture<TestHostComponent>;
  let host: TestHostComponent;
  let inputEl: HTMLInputElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TestHostComponent, PlateMaskDirective],
    }).compileComponents();

    fixture = TestBed.createComponent(TestHostComponent);
    host = fixture.componentInstance;
    fixture.detectChanges();
    inputEl = fixture.nativeElement.querySelector("#test-plate");
  });

  const setInputValue = (value: string, caretPos?: number): void => {
    inputEl.focus();
    inputEl.value = value;
    const pos = caretPos ?? value.length;
    inputEl.setSelectionRange(pos, pos);
    inputEl.dispatchEvent(new Event("input", { bubbles: true }));
  };

  it("should create input element with directive attached", () => {
    expect(inputEl).toBeTruthy();
  });

  describe("Colombian Automobile (CO + CAR: AAA-000)", () => {
    beforeEach(() => {
      host.country.set("CO");
      host.vehicleType.set("CAR");
      fixture.detectChanges();
    });

    it("should format lowercase alphanumeric string into AAA-000", () => {
      setInputValue("abc123");
      expect(inputEl.value).toBe("ABC-123");
    });

    it("should emit normalized raw plate via rawPlateChange when formatting 'abc-123'", () => {
      setInputValue("abc-123");
      expect(inputEl.value).toBe("ABC-123");
      expect(host.rawPlate()).toBe("ABC123");
    });

    it("should sanitize spaces, dots and symbols", () => {
      setInputValue("a.b-c 1@2#3");
      expect(inputEl.value).toBe("ABC-123");
    });

    it("should format progressively as operator types", () => {
      setInputValue("a");
      expect(inputEl.value).toBe("A");

      setInputValue("ab");
      expect(inputEl.value).toBe("AB");

      setInputValue("abc");
      expect(inputEl.value).toBe("ABC");

      setInputValue("abc1");
      expect(inputEl.value).toBe("ABC-1");

      setInputValue("abc12");
      expect(inputEl.value).toBe("ABC-12");

      setInputValue("abc123");
      expect(inputEl.value).toBe("ABC-123");
    });

    it("should truncate characters exceeding 6 alphanumeric characters", () => {
      setInputValue("abc12345");
      expect(inputEl.value).toBe("ABC-123");
    });

    it("should strictly truncate to 6 alphanumeric characters when typing 7 or more characters", () => {
      setInputValue("ABC123XYZ");
      expect(inputEl.value).toBe("ABC-123");
    });

    it("should prevent typing additional characters when maximum length is reached (braking mechanism)", () => {
      setInputValue("ABC123");
      expect(inputEl.value).toBe("ABC-123");

      const event = new KeyboardEvent("keydown", {
        bubbles: true,
        cancelable: true,
        key: "4",
      });
      const preventSpy = vi.spyOn(event, "preventDefault");
      inputEl.dispatchEvent(event);

      expect(preventSpy).toHaveBeenCalled();
    });
  });

  describe("Colombian Motorcycle (CO + MOTORCYCLE: AAA-00A)", () => {
    beforeEach(() => {
      host.country.set("CO");
      host.vehicleType.set("MOTORCYCLE");
      fixture.detectChanges();
    });

    it("should format motorcycle plate with ending letter", () => {
      setInputValue("abc12d");
      expect(inputEl.value).toBe("ABC-12D");
    });

    it("should format motorcycle progressively", () => {
      setInputValue("abc1");
      expect(inputEl.value).toBe("ABC-1");

      setInputValue("abc12");
      expect(inputEl.value).toBe("ABC-12");

      setInputValue("abc12d");
      expect(inputEl.value).toBe("ABC-12D");
    });
  });

  describe("Venezuelan Vehicle (VE: AA-000-AA)", () => {
    beforeEach(() => {
      host.country.set("VE");
      host.vehicleType.set("CAR");
      fixture.detectChanges();
    });

    it("should format Venezuelan 7-character plate to AA-000-AA", () => {
      setInputValue("ab123cd");
      expect(inputEl.value).toBe("AB-123-CD");
    });

    it("should format Venezuelan plate progressively", () => {
      setInputValue("a");
      expect(inputEl.value).toBe("A");

      setInputValue("ab");
      expect(inputEl.value).toBe("AB");

      setInputValue("ab1");
      expect(inputEl.value).toBe("AB-1");

      setInputValue("ab123");
      expect(inputEl.value).toBe("AB-123");

      setInputValue("ab123c");
      expect(inputEl.value).toBe("AB-123-C");

      setInputValue("ab123cd");
      expect(inputEl.value).toBe("AB-123-CD");
    });

    it("should truncate Venezuelan plate exceeding 7 alphanumeric characters", () => {
      setInputValue("ab123cd99");
      expect(inputEl.value).toBe("AB-123-CD");
    });
  });

  describe("Unplated Mode (UNPLATED)", () => {
    beforeEach(() => {
      host.country.set("UNPLATED");
      fixture.detectChanges();
    });

    it("should leave raw input unaltered when country is UNPLATED", () => {
      setInputValue("moto-sin-placa-123");
      expect(inputEl.value).toBe("moto-sin-placa-123");
    });
  });

  describe("Caret Positioning & Delimiter Handling", () => {
    beforeEach(() => {
      host.country.set("CO");
      host.vehicleType.set("CAR");
      fixture.detectChanges();
    });

    it("should preserve caret position when inserting character before hyphen", () => {
      // cursor between A and C
      setInputValue("AC-123", 1);
      // simulate inserting B
      inputEl.value = "ABC-123";
      inputEl.setSelectionRange(2, 2);
      inputEl.dispatchEvent(new Event("input", { bubbles: true }));

      expect(inputEl.value).toBe("ABC-123");
      expect(inputEl.selectionStart).toBe(2);
      expect(inputEl.selectionEnd).toBe(2);
    });

    it("should preserve caret after hyphen insertion", () => {
      setInputValue("ABC1", 4);
      expect(inputEl.value).toBe("ABC-1");
      expect(inputEl.selectionStart).toBe(5);
    });

    it("should handle backspace across hyphen without getting trapped", () => {
      setInputValue("ABC-123");
      // Place cursor right after the hyphen: position 4 (index after 'ABC-')
      inputEl.setSelectionRange(4, 4);

      // Trigger keydown for Backspace
      const keyEvent = new KeyboardEvent("keydown", {
        bubbles: true,
        cancelable: true,
        key: "Backspace",
      });
      inputEl.dispatchEvent(keyEvent);

      // Simulate what the browser produces after deleting '-' from "ABC-123"
      setInputValue("ABC123", 3);
      expect(inputEl.value).toBe("AB-123");
    });

    it("should smoothly support backspacing character by character without reverting", () => {
      setInputValue("ABC123");
      expect(inputEl.value).toBe("ABC-123");

      // Backspacing '3'
      setInputValue("ABC-12");
      expect(inputEl.value).toBe("ABC-12");

      // Backspacing '2'
      setInputValue("ABC-1");
      expect(inputEl.value).toBe("ABC-1");

      // Backspacing '1'
      setInputValue("ABC-");
      expect(inputEl.value).toBe("ABC");

      // Backspacing 'C'
      setInputValue("AB");
      expect(inputEl.value).toBe("AB");

      // Backspacing 'B'
      setInputValue("A");
      expect(inputEl.value).toBe("A");

      // Backspacing 'A'
      setInputValue("");
      expect(inputEl.value).toBe("");
    });
  });

  describe("Dynamic Signal Changes", () => {
    it("should re-format plate when country changes from CO to VE", () => {
      host.country.set("CO");
      host.vehicleType.set("CAR");
      fixture.detectChanges();

      setInputValue("AB123C");
      // In CO car, 6 chars max -> formatted AB1-23C
      expect(inputEl.value).toBe("AB1-23C");

      // Switch to VE
      host.country.set("VE");
      fixture.detectChanges();

      // Trigger directive refresh
      inputEl.dispatchEvent(new Event("input", { bubbles: true }));
      expect(inputEl.value).toBe("AB-123-C");

      // Now with VE active, typing 7th character formats to AA-000-AA
      setInputValue("AB123CD");
      expect(inputEl.value).toBe("AB-123-CD");
    });
  });

  describe("Automatic Country Detection (AUTO)", () => {
    beforeEach(() => {
      host.country.set("AUTO");
      host.vehicleType.set("CAR");
      fixture.detectChanges();
    });

    it("should format abc123 as ABC-123 and detect CO", () => {
      setInputValue("abc123");
      expect(inputEl.value).toBe("ABC-123");
      expect(host.detectedCountry()).toBe("CO");
    });

    it("should format ab123cd as AB-123-CD and detect VE", () => {
      setInputValue("ab123cd");
      expect(inputEl.value).toBe("AB-123-CD");
      expect(host.detectedCountry()).toBe("VE");
    });

    it("should detect VE for Venezuelan moto, carga, and taxi prefixes in AUTO mode", () => {
      setInputValue("7");
      expect(inputEl.value).toBe("7");
      expect(host.detectedCountry()).toBe("VE");

      setInputValue("7a1b2cd");
      expect(inputEl.value).toBe("7A-1B2-CD");
      expect(host.detectedCountry()).toBe("VE");

      setInputValue("a1");
      expect(inputEl.value).toBe("A1");
      expect(host.detectedCountry()).toBe("VE");

      setInputValue("a12bc3d");
      expect(inputEl.value).toBe("A1-2BC-3D");
      expect(host.detectedCountry()).toBe("VE");

      setInputValue("ab1c23d");
      expect(inputEl.value).toBe("AB-1C2-3D");
      expect(host.detectedCountry()).toBe("VE");
    });

    it("should default to CO when typing fewer than 3 characters", () => {
      setInputValue("ab");
      expect(inputEl.value).toBe("AB");
      expect(host.detectedCountry()).toBe("CO");
    });

    it("should format Colombian motorcycle correctly in AUTO mode", () => {
      host.vehicleType.set("MOTORCYCLE");
      fixture.detectChanges();
      setInputValue("abc12d");
      expect(inputEl.value).toBe("ABC-12D");
      expect(host.detectedCountry()).toBe("CO");
    });

    it("should switch detection when changing plate input in AUTO mode", () => {
      setInputValue("abc123");
      expect(inputEl.value).toBe("ABC-123");
      expect(host.detectedCountry()).toBe("CO");

      setInputValue("ab123cd");
      expect(inputEl.value).toBe("AB-123-CD");
      expect(host.detectedCountry()).toBe("VE");
    });

    it("should handle invalid or overlong inputs in AUTO mode without throwing", () => {
      expect(() => setInputValue("123")).not.toThrow();
      expect(inputEl.value).toBe("12-3");
      expect(host.detectedCountry()).toBe("VE");

      expect(() => setInputValue("ABC1234")).not.toThrow();
      expect(inputEl.value).toBe("ABC-123");
      expect(host.detectedCountry()).toBe("CO");

      expect(() => setInputValue("ABCD1234")).not.toThrow();
      expect(inputEl.value).toBe("ABC-D12");
      expect(host.detectedCountry()).toBe("CO");
    });
  });
});
