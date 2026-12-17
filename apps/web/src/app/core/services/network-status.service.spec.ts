import { provideZonelessChangeDetection } from "@angular/core";
import { TestBed } from "@angular/core/testing";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { NetworkStatusService } from "./network-status.service";

describe("NetworkStatusService", () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideZonelessChangeDetection(), NetworkStatusService],
    });
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("initializes isOnline from navigator.onLine", () => {
    vi.spyOn(navigator, "onLine", "get").mockReturnValue(false);

    const service = TestBed.inject(NetworkStatusService);

    expect(service.isOnline()).toBe(false);
  });

  it("reacts to window offline and online events", () => {
    vi.spyOn(navigator, "onLine", "get").mockReturnValue(true);

    const service = TestBed.inject(NetworkStatusService);
    expect(service.isOnline()).toBe(true);

    window.dispatchEvent(new Event("offline"));
    expect(service.isOnline()).toBe(false);

    window.dispatchEvent(new Event("online"));
    expect(service.isOnline()).toBe(true);
  });

  it("removes window event listeners when destroyed", () => {
    vi.spyOn(navigator, "onLine", "get").mockReturnValue(true);

    const service = TestBed.inject(NetworkStatusService);
    TestBed.resetTestingModule();

    window.dispatchEvent(new Event("offline"));
    expect(service.isOnline()).toBe(true);
  });
});
