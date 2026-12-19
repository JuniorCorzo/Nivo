import { ApplicationRef, provideZonelessChangeDetection } from "@angular/core";
import { TestBed } from "@angular/core/testing";
import type {
  UnrecoverableStateEvent,
  VersionEvent,
} from "@angular/service-worker";
import { SwUpdate } from "@angular/service-worker";
import { BehaviorSubject, Subject } from "rxjs";
import { afterEach, describe, expect, it, vi } from "vitest";

import { PWA_RELOAD_FN, PwaUpdateService } from "./pwa-update.service";

interface SwUpdateMock {
  isEnabled: boolean;
  versionUpdates: Subject<VersionEvent>;
  unrecoverable: Subject<UnrecoverableStateEvent>;
  activateUpdate: ReturnType<typeof vi.fn>;
  checkForUpdate: ReturnType<typeof vi.fn>;
}

const createSwUpdateMock = (isEnabled: boolean): SwUpdateMock => ({
  activateUpdate: vi.fn().mockResolvedValue(true),
  checkForUpdate: vi.fn().mockResolvedValue(false),
  isEnabled,
  unrecoverable: new Subject<UnrecoverableStateEvent>(),
  versionUpdates: new Subject<VersionEvent>(),
});

describe("PwaUpdateService", () => {
  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  it("does nothing when SwUpdate is disabled", () => {
    const swMock = createSwUpdateMock(false);
    const isStable$ = new BehaviorSubject(true);

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        PwaUpdateService,
        { provide: SwUpdate, useValue: swMock },
        {
          provide: ApplicationRef,
          useValue: { isStable: isStable$.asObservable() },
        },
      ],
    });

    const service = TestBed.inject(PwaUpdateService);

    swMock.versionUpdates.next({
      currentVersion: { hash: "v1" },
      latestVersion: { hash: "v2" },
      type: "VERSION_READY",
    });

    expect(service.updateAvailable()).toBe(false);
    expect(service.unrecoverableError()).toBe(false);
    expect(swMock.checkForUpdate).not.toHaveBeenCalled();
  });

  it("sets updateAvailable to true on VERSION_READY and supports dismiss", () => {
    const swMock = createSwUpdateMock(true);
    const isStable$ = new BehaviorSubject(false);

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        PwaUpdateService,
        { provide: SwUpdate, useValue: swMock },
        {
          provide: ApplicationRef,
          useValue: { isStable: isStable$.asObservable() },
        },
      ],
    });

    const service = TestBed.inject(PwaUpdateService);
    expect(service.updateAvailable()).toBe(false);

    swMock.versionUpdates.next({
      currentVersion: { hash: "v1" },
      latestVersion: { hash: "v2" },
      type: "VERSION_READY",
    });

    expect(service.updateAvailable()).toBe(true);

    service.dismissUpdate();
    expect(service.updateAvailable()).toBe(false);
  });

  it("sets unrecoverableError to true when SwUpdate emits unrecoverable", () => {
    const swMock = createSwUpdateMock(true);
    const isStable$ = new BehaviorSubject(false);

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        PwaUpdateService,
        { provide: SwUpdate, useValue: swMock },
        {
          provide: ApplicationRef,
          useValue: { isStable: isStable$.asObservable() },
        },
      ],
    });

    const service = TestBed.inject(PwaUpdateService);

    swMock.unrecoverable.next({
      reason: "Hash mismatch",
      type: "UNRECOVERABLE_STATE",
    });

    expect(service.unrecoverableError()).toBe(true);
  });

  it("activates update and calls reload function", async () => {
    const swMock = createSwUpdateMock(true);
    const reloadSpy = vi.fn();
    const isStable$ = new BehaviorSubject(false);

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        PwaUpdateService,
        { provide: SwUpdate, useValue: swMock },
        {
          provide: ApplicationRef,
          useValue: { isStable: isStable$.asObservable() },
        },
        { provide: PWA_RELOAD_FN, useValue: reloadSpy },
      ],
    });

    const service = TestBed.inject(PwaUpdateService);
    await service.activateUpdate();

    expect(swMock.activateUpdate).toHaveBeenCalledTimes(1);
    expect(reloadSpy).toHaveBeenCalledTimes(1);
  });

  it("checks for update when document becomes visible", () => {
    const swMock = createSwUpdateMock(true);
    const isStable$ = new BehaviorSubject(false);

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        PwaUpdateService,
        { provide: SwUpdate, useValue: swMock },
        {
          provide: ApplicationRef,
          useValue: { isStable: isStable$.asObservable() },
        },
      ],
    });

    TestBed.inject(PwaUpdateService);
    vi.spyOn(document, "visibilityState", "get").mockReturnValue("visible");
    document.dispatchEvent(new Event("visibilitychange"));

    expect(swMock.checkForUpdate).toHaveBeenCalledTimes(1);
  });

  it("throttles visibilitychange update checks within cooldown window", () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date("2026-12-18T12:00:00Z"));

    const swMock = createSwUpdateMock(true);
    const isStable$ = new BehaviorSubject(false);

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        PwaUpdateService,
        { provide: SwUpdate, useValue: swMock },
        {
          provide: ApplicationRef,
          useValue: { isStable: isStable$.asObservable() },
        },
      ],
    });

    TestBed.inject(PwaUpdateService);
    vi.spyOn(document, "visibilityState", "get").mockReturnValue("visible");

    document.dispatchEvent(new Event("visibilitychange"));
    expect(swMock.checkForUpdate).toHaveBeenCalledTimes(1);

    vi.advanceTimersByTime(30_000);
    document.dispatchEvent(new Event("visibilitychange"));
    expect(swMock.checkForUpdate).toHaveBeenCalledTimes(1);

    vi.advanceTimersByTime(5 * 60 * 1000);
    document.dispatchEvent(new Event("visibilitychange"));
    expect(swMock.checkForUpdate).toHaveBeenCalledTimes(2);
  });
});
