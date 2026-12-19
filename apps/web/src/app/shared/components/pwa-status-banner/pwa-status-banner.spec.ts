import { provideZonelessChangeDetection, signal } from "@angular/core";
import { TestBed } from "@angular/core/testing";
import { NetworkStatusService } from "@core/services/network-status.service";
import { PwaInstallService } from "@core/services/pwa-install.service";
import { PwaUpdateService } from "@core/services/pwa-update.service";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { PwaStatusBannerComponent } from "./pwa-status-banner";

describe("PwaStatusBannerComponent", () => {
  const isOnline = signal(true);
  const updateAvailable = signal(false);
  const unrecoverableError = signal(false);
  const shouldShowPrompt = signal(false);

  const activateUpdate = vi.fn().mockResolvedValue(undefined);
  const dismissUpdate = vi.fn();
  const promptInstall = vi.fn().mockResolvedValue("accepted");
  const dismissPrompt = vi.fn();

  beforeEach(async () => {
    isOnline.set(true);
    updateAvailable.set(false);
    unrecoverableError.set(false);
    shouldShowPrompt.set(false);
    vi.clearAllMocks();

    await TestBed.configureTestingModule({
      imports: [PwaStatusBannerComponent],
      providers: [
        provideZonelessChangeDetection(),
        {
          provide: NetworkStatusService,
          useValue: { isOnline: isOnline.asReadonly() },
        },
        {
          provide: PwaUpdateService,
          useValue: {
            activateUpdate,
            dismissUpdate,
            unrecoverableError: unrecoverableError.asReadonly(),
            updateAvailable: updateAvailable.asReadonly(),
          },
        },
        {
          provide: PwaInstallService,
          useValue: {
            dismissPrompt,
            promptInstall,
            shouldShowPrompt: shouldShowPrompt.asReadonly(),
          },
        },
      ],
    }).compileComponents();
  });

  it("renders nothing when online and no pwa notification is active", () => {
    const fixture = TestBed.createComponent(PwaStatusBannerComponent);
    fixture.detectChanges();

    const host = fixture.nativeElement as HTMLElement;
    expect(host.querySelector("[role='status']")).toBeNull();
  });

  it("prioritizes offline banner over update and install prompts", () => {
    isOnline.set(false);
    updateAvailable.set(true);
    shouldShowPrompt.set(true);

    const fixture = TestBed.createComponent(PwaStatusBannerComponent);
    fixture.detectChanges();

    const host = fixture.nativeElement as HTMLElement;
    expect(host.textContent).toContain(APP_TEXTS.pwa.offline.title);
    expect(host.textContent).not.toContain(APP_TEXTS.pwa.update.title);
    expect(host.textContent).not.toContain(APP_TEXTS.pwa.install.title);
  });

  it("renders unrecoverable error banner and triggers activateUpdate on click", () => {
    unrecoverableError.set(true);

    const fixture = TestBed.createComponent(PwaStatusBannerComponent);
    fixture.detectChanges();

    const host = fixture.nativeElement as HTMLElement;
    expect(host.textContent).toContain(APP_TEXTS.pwa.unrecoverable.title);

    const actionBtn = host.querySelector<HTMLElement>("nv-button");
    expect(actionBtn).not.toBeNull();
    actionBtn?.click();

    expect(activateUpdate).toHaveBeenCalledTimes(1);
  });

  it("renders update banner and wires update and dismiss actions", () => {
    updateAvailable.set(true);

    const fixture = TestBed.createComponent(PwaStatusBannerComponent);
    fixture.detectChanges();

    const host = fixture.nativeElement as HTMLElement;
    expect(host.textContent).toContain(APP_TEXTS.pwa.update.title);

    const buttons = host.querySelectorAll<HTMLElement>("nv-button");
    expect(buttons.length).toBe(2);

    buttons[0].click();
    expect(activateUpdate).toHaveBeenCalledTimes(1);

    buttons[1].click();
    expect(dismissUpdate).toHaveBeenCalledTimes(1);

    const dismissNativeButton = buttons[1].querySelector("button");
    expect(dismissNativeButton?.textContent?.trim()).toBe(
      APP_TEXTS.pwa.update.dismissAriaLabel
    );
    expect(buttons[1].getAttribute("aria-label")).toBeNull();
  });

  it("renders install banner and wires install and dismiss actions", () => {
    shouldShowPrompt.set(true);

    const fixture = TestBed.createComponent(PwaStatusBannerComponent);
    fixture.detectChanges();

    const host = fixture.nativeElement as HTMLElement;
    expect(host.textContent).toContain(APP_TEXTS.pwa.install.title);

    const buttons = host.querySelectorAll<HTMLElement>("nv-button");
    expect(buttons.length).toBe(2);

    buttons[0].click();
    expect(promptInstall).toHaveBeenCalledTimes(1);

    buttons[1].click();
    expect(dismissPrompt).toHaveBeenCalledTimes(1);

    const dismissNativeButton = buttons[1].querySelector("button");
    expect(dismissNativeButton?.textContent?.trim()).toBe(
      APP_TEXTS.pwa.install.dismissAriaLabel
    );
    expect(buttons[1].getAttribute("aria-label")).toBeNull();
  });
});
