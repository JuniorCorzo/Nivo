# Documentation Standards

## 1. Two-Tier Documentation Strategy

- **In-Repo Native Code Docs (English):**
  - `apps/api` (Java 25 / Spring Boot 4): Valid Javadoc (`-Xdoclint:all,-missing`) on public contracts, domain models, use cases, gateways, adapters, and config + Springdoc OpenAPI (`@Tag`, `@Operation`, `@ApiResponses`, `@Schema`) for Scalar UI and `ng-openapi-gen`.
  - `apps/web` (Angular 22 / TypeScript 6): TSDoc/JSDoc on `core`, `shared`, and `features` (excluding `core/api/generated/` and `*.spec.ts`), validated with TypeDoc (`pnpm run docs:web`).
  - `libs/design-system`: TSDoc/JSDoc on all public exports + Storybook `tags: ['autodocs']`.
- **Global & Architecture Docs:**
  - General documentation and visual architecture diagrams live in the dedicated **AFFiNE `Nivo` workspace**.
  - Root `README.md`, module READMEs, and `ARCHITECTURE.md` stay concise, accurate, and in **English**, linking to AFFiNE and native doc commands.

## 2. Markdown, OpenSpec & Mermaid Rules

- Write OpenSpec proposals and specifications in short paragraphs with explicit line breaks (never single-line walls of text).
- Surround headings (`#`, `##`, `###`) and lists with blank lines.
- Always quote Mermaid subgraph titles and node labels containing parentheses, slashes, or special characters.
- Follow the `.agents/skills/nivo-docs/SKILL.md` skill when adding or updating documentation.
