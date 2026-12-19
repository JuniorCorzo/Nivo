import { provideZonelessChangeDetection } from "@angular/core";
import { TestBed } from "@angular/core/testing";
import type { BeforeInstallPromptEvent } from "@core/models/pwa.model";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import {
  PWA_INSTALL_DISMISSED_KEY,
  PwaInstallService,
} from "./pwa-install.service";

const createInstallPromptEvent = (
  outcome: "accepted" | "dismissed"
): BeforeInstallPromptEvent => {
  /* SAFETY: Test helper augments Event with BeforeInstallPromptEvent fields */
  const event = new Event("beforeinstallprompt", {
    cancelable: true,
  }) as BeforeInstallPromptEvent;

  Object.defineProperty(event, "platforms", { value: ["web"] });
  Object.defineProperty(event, "prompt", {
    value: vi.fn().mockResolvedValue(undefined),
  });
  Object.defineProperty(event, "userChoice", {
    configurable: true,
    value: Promise.resolve({ outcome, platform: "web" }),
  });

  return event;
};

describe("PwaInstallService", () => {
  beforeEach(() => {
    localStorage.removeItem(PWA_INSTALL_DISMISSED_KEY);
    TestBed.configureTestingModule({
      providers: [provideZonelessChangeDetection(), PwaInstallService],
    });
  });

  afterEach(() => {
    localStorage.removeItem(PWA_INSTALL_DISMISSED_KEY);
    vi.restoreAllMocks();
    TestBed.resetTestingModule();
  });

  it("returns unavailable when no beforeinstallprompt event was captured", async () => {
    const service = TestBed.inject(PwaInstallService);

    expect(service.canInstall()).toBe(false);
    expect(service.shouldShowPrompt()).toBe(false);
    expect(await service.promptInstall()).toBe("unavailable");
  });

  it("captures beforeinstallprompt, prevents default, and resolves accepted install", async () => {
    const service = TestBed.inject(PwaInstallService);
    const event = createInstallPromptEvent("accepted");
    const preventDefaultSpy = vi.spyOn(event, "preventDefault");

    window.dispatchEvent(event);

    expect(preventDefaultSpy).toHaveBeenCalledTimes(1);
    expect(service.canInstall()).toBe(true);
    expect(service.shouldShowPrompt()).toBe(true);

    const outcome = await service.promptInstall();

    expect(outcome).toBe("accepted");
    expect(event.prompt).toHaveBeenCalledTimes(1);
    expect(service.canInstall()).toBe(false);
  });

  it("marks app as installed when appinstalled event fires", () => {
    const service = TestBed.inject(PwaInstallService);
    window.dispatchEvent(createInstallPromptEvent("dismissed"));
    expect(service.canInstall()).toBe(true);

    window.dispatchEvent(new Event("appinstalled"));

    expect(service.isInstalled()).toBe(true);
    expect(service.canInstall()).toBe(false);
    expect(service.shouldShowPrompt()).toBe(false);
  });

  it("persists dismissed state in localStorage", () => {
    const service = TestBed.inject(PwaInstallService);
    window.dispatchEvent(createInstallPromptEvent("dismissed"));

    service.dismissPrompt();

    expect(service.isDismissed()).toBe(true);
    expect(service.shouldShowPrompt()).toBe(false);
    expect(localStorage.getItem(PWA_INSTALL_DISMISSED_KEY)).toBe("true");
  });

  it("returns unavailable when prompt() rejects", async () => {
    const service = TestBed.inject(PwaInstallService);
    const event = createInstallPromptEvent("accepted");
    vi.spyOn(event, "prompt").mockRejectedValue(new Error("Prompt rejected"));

    window.dispatchEvent(event);

    expect(await service.promptInstall()).toBe("unavailable");
    expect(service.canInstall()).toBe(false);
  });

  it("returns unavailable when userChoice rejects", async () => {
    const service = TestBed.inject(PwaInstallService);
    const event = createInstallPromptEvent("accepted");
    Object.defineProperty(event, "userChoice", {
      get: () => Promise.reject(new Error("Choice failed")),
    });

    window.dispatchEvent(event);

    expect(await service.promptInstall()).toBe("unavailable");
    expect(service.canInstall()).toBe(false);
  });
});
