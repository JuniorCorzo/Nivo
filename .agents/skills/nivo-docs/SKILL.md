---
name: nivo-docs
description: "Trigger: document code, javadoc, tsdoc, openapi, storybook, readme, architecture docs, affine docs. Apply Nivo native code and global documentation standards."
license: Apache-2.0
metadata:
  author: "angelcorzo"
  version: "1.0"
---

## Activation Contract

Activate when creating, updating, or reviewing:
- Backend Java Javadocs or Springdoc/Scalar OpenAPI annotations (`apps/api`).
- Frontend Angular/TypeScript TSDocs (`apps/web`) or Design System TSDocs and Storybook stories (`libs/design-system`).
- Repository `README.md`, module READMEs, `ARCHITECTURE.md`, or general docs and diagrams in the AFFiNE `Nivo` workspace.

## Hard Rules

- Write all in-repo code docs, OpenAPI descriptions, READMEs, and `ARCHITECTURE.md` in **English**.
- Never alter executable runtime logic, method signatures, or API contracts during documentation-only passes.
- Document public APIs, domain invariants, use cases, gateways, services, stores, components, and non-obvious decisions; omit boilerplate comments that restate trivial code.
- Quote all Mermaid subgraph titles and node labels containing parentheses or special characters.
- Run the stack-appropriate doc and format checks before claiming completion.

## Decision Gates

| Target Surface | Reference to Read First | Verification Command |
|---|---|---|
| `apps/api` (Java 25 / Spring Boot 4 / OpenAPI) | `references/java-javadoc-openapi.md` | `./apps/api/gradlew -p apps/api spotlessCheck javadoc` |
| `apps/web` or `libs/design-system` (TS / Angular / Storybook) | `references/typescript-angular-storybook.md` | `pnpm run docs:web` / `pnpm --filter @nivo-sass/design-system build-storybook` / `pnpm run format:check` |
| `README.md`, `ARCHITECTURE.md`, AFFiNE `Nivo` workspace, diagrams | `references/affine-global-and-readme.md` | Verify links, versions, and Mermaid syntax |

## Execution Steps

1. Identify the target surface from the Decision Gates table and read only its matching reference file.
2. Inspect the real source code or config before writing or updating any claim, version, endpoint, or diagram.
3. Apply the native documentation format for that language without changing runtime behavior.
4. Run the verification command for every touched surface and fix any warnings, broken links, or formatting drift.
5. Commit documentation changes using Conventional Commits scoped to the module (`docs(domain)`, `docs(web)`, `docs(design-system)`, `docs`).

## Output Contract

Return:
- Files or AFFiNE pages created/updated.
- Exact verification commands executed and their pass/fail status.
- Any remaining doc gaps or external blockers (for example, MCP connectivity).

## References

- `references/java-javadoc-openapi.md` — Javadoc, `{@link}`, and Springdoc/Scalar OpenAPI conventions for `apps/api`.
- `references/typescript-angular-storybook.md` — TSDoc/JSDoc, TypeDoc, and Storybook autodocs conventions for `apps/web` and `libs/design-system`.
- `references/affine-global-and-readme.md` — AFFiNE `Nivo` workspace structure, architecture diagrams, and `README.md` / `ARCHITECTURE.md` rules.
