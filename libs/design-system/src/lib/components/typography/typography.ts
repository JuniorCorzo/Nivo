import { ChangeDetectionStrategy, Component } from "@angular/core";

/** Level-1 display heading typography primitive (`3xl`, bold). */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class:
      "block scroll-m-20 text-3xl font-bold tracking-tight text-foreground font-sans",
  },
  selector: "nv-h1",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographyH1 {}

/** Level-2 section heading typography primitive (`2xl`, semibold). */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class:
      "block scroll-m-20 text-2xl font-semibold tracking-tight text-foreground font-sans",
  },
  selector: "nv-h2",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographyH2 {}

/** Level-3 subsection heading typography primitive (`xl`, semibold). */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class:
      "block scroll-m-20 text-xl font-semibold tracking-tight text-foreground font-sans",
  },
  selector: "nv-h3",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographyH3 {}

/** Level-4 heading typography primitive (`lg`, semibold). */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class:
      "block scroll-m-20 text-lg font-semibold tracking-tight text-foreground font-sans",
  },
  selector: "nv-h4",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographyH4 {}

/** Level-5 heading typography primitive (`base`, semibold). */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class:
      "block scroll-m-20 text-base font-semibold tracking-tight text-foreground font-sans",
  },
  selector: "nv-h5",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographyH5 {}

/** Level-6 heading typography primitive (`sm`, semibold). */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class:
      "block scroll-m-20 text-sm font-semibold tracking-tight text-foreground font-sans",
  },
  selector: "nv-h6",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographyH6 {}

/** Body paragraph typography primitive with comfortable line height. */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: "block leading-7 text-[var(--foreground)] font-sans",
  },
  selector: "nv-p",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographyP {}

/** Inline sans-serif text primitive (`sm`). */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: "text-sm text-[var(--foreground)] font-sans",
  },
  selector: "nv-span",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographySpan {}

/** Secondary muted text primitive for captions, helper labels, and metadata. */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: "text-sm text-[var(--muted-foreground)] font-sans",
  },
  selector: "nv-muted",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographyMuted {}

/** Monospace text primitive suited for license plates, ticket codes, and numeric amounts. */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: "font-mono text-sm text-[var(--foreground)]",
  },
  selector: "nv-mono",
  standalone: true,
  template: `<ng-content />`,
})
export class TypographyMono {}
