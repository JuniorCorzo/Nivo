/**
 * Category of personal data processed by the platform, with purpose and retention policy.
 */
export interface LegalDataCategory {
  readonly category: string;
  readonly examples: string;
  readonly purpose: string;
  readonly retention: string;
}

/**
 * Individual data subject right (ARCO / Habeas Data).
 */
export interface LegalRight {
  readonly description: string;
  readonly title: string;
}

/**
 * Single section inside a structured legal document page.
 */
export interface LegalSection {
  readonly bullets?: readonly string[];
  readonly id: string;
  readonly paragraphs: readonly string[];
  readonly title: string;
}

/**
 * Metadata and content structure shared by legal pages (privacy policy, data deletion, terms).
 */
export interface LegalDocument {
  readonly contactEmail: string;
  readonly dataCategories: readonly LegalDataCategory[];
  readonly effectiveDate: string;
  readonly rights: readonly LegalRight[];
  readonly sections: readonly LegalSection[];
  readonly subtitle: string;
  readonly title: string;
  readonly version: string;
}
