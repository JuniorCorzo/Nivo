import { TestBed } from "@angular/core/testing";
import type { ComponentFixture } from "@angular/core/testing";
import { provideRouter } from "@angular/router";
import { APP_TEXTS } from "@shared/constants/app-texts.constant";
import { beforeEach, describe, expect, it } from "vitest";

import { PrivacyPolicyPageComponent } from "./privacy-policy-page";

describe("PrivacyPolicyPageComponent", () => {
  let component: PrivacyPolicyPageComponent;
  let fixture: ComponentFixture<PrivacyPolicyPageComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PrivacyPolicyPageComponent],
      providers: [provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(PrivacyPolicyPageComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it("should create the privacy policy page", () => {
    expect(component).toBeTruthy();
  });

  it("should render title, effective date, and version metadata", () => {
    /* SAFETY: Fixture native element is an HTMLElement */
    const compiled = fixture.nativeElement as HTMLElement;
    const { privacyPolicy } = APP_TEXTS.legal;

    expect(compiled.querySelector("h1")?.textContent).toContain(
      privacyPolicy.title
    );
    expect(compiled.textContent).toContain(privacyPolicy.effectiveDate);
    expect(compiled.textContent).toContain(privacyPolicy.version);
  });

  it("should render all policy sections with matching table of contents links", () => {
    /* SAFETY: Fixture native element is an HTMLElement */
    const compiled = fixture.nativeElement as HTMLElement;
    const { sections } = APP_TEXTS.legal.privacyPolicy;

    for (const section of sections) {
      const sectionEl = compiled.querySelector(`#${section.id}`);
      const tocLink = compiled.querySelector(`a[href="#${section.id}"]`);
      expect(sectionEl).toBeTruthy();
      expect(sectionEl?.textContent).toContain(section.title);
      expect(tocLink).toBeTruthy();
    }
  });

  it("should render collected personal data categories and retention table", () => {
    /* SAFETY: Fixture native element is an HTMLElement */
    const compiled = fixture.nativeElement as HTMLElement;
    const { dataCategories } = APP_TEXTS.legal.privacyPolicy;

    const rows = compiled.querySelectorAll("tbody tr");
    expect(rows.length).toBe(dataCategories.length);

    for (const category of dataCategories) {
      expect(compiled.textContent).toContain(category.category);
      expect(compiled.textContent).toContain(category.retention);
    }
  });

  it("should display contact email and data subject rights", () => {
    /* SAFETY: Fixture native element is an HTMLElement */
    const compiled = fixture.nativeElement as HTMLElement;
    const { contactEmail, rights } = APP_TEXTS.legal.privacyPolicy;

    expect(compiled.textContent).toContain(contactEmail);
    for (const right of rights) {
      expect(compiled.textContent).toContain(right.title);
    }
  });
});
