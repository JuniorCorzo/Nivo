export type PwaInstallOutcome = "accepted" | "dismissed" | "unavailable";

export type PwaBannerKind =
  | "offline"
  | "unrecoverable"
  | "update"
  | "install"
  | null;

export interface BeforeInstallPromptEvent extends Event {
  readonly platforms: string[];
  readonly userChoice: Promise<{
    outcome: "accepted" | "dismissed";
    platform: string;
  }>;
  prompt: () => Promise<void>;
}
