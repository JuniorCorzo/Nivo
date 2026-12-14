# ANC-89: Native Code Docs, AFFiNE Global Workspace & README
Branch: `angelcorzo/anc-89-code-and-global-docs` (worktree `/home/juniorcorzo/Work/projects/Nivo-worktrees/anc-89`)
Plan: `implementation_plan.md` | Linear: `ANC-89`

## Specs

- **S1:** Configure native documentation tooling and validation commands (`apps/api/build.gradle` Javadoc task, `apps/web/typedoc.json`, root `package.json` `docs:*` scripts, `.gitignore` generated outputs).
- **S2:** Create reusable documentation skill `.agents/skills/nivo-docs/` (with modular `references/` for Java, TypeScript/Angular/Storybook, and AFFiNE/README), update `.agents/rules/documentation-standards.md`, and register in `AGENTS.md`.
- **S3:** Update outdated root `README.md`, align module READMEs (`apps/api/README.md`, `apps/web/README.md`, `libs/design-system/README.md`), and replace stale `ARCHITECTURE.md` with accurate overview + link to AFFiNE `Nivo` workspace.
- **S4:** Complete native backend documentation (`apps/api`): Javadoc across Clean Architecture layers (domain, usecase, entry-point, adapter/config) + OpenAPI/Scalar polish (`@Tag`, `@Operation`, `@ApiResponses`, `@Schema`) verified with `./gradlew spotlessCheck javadoc test`.
- **S5:** Complete native frontend & design-system documentation (`libs/design-system` TSDoc + Storybook autodocs; `apps/web` TSDoc on `core`, `shared`, `features` excluding `generated/`) verified with TypeDoc, Storybook build, tests, and `oxfmt`.
- **S6:** Create dedicated `Nivo` workspace in AFFiNE with general project documentation and architecture diagrams (C4, Clean Architecture, auth/multi-tenant, check-in/out & pricing engine, ER, deployment topology) once `affine` MCP tools are enabled.

## Tasks

- [x] **T1** (S1) | route: inline | commit: `41c6da4b` — Configure Javadoc & TypeDoc tooling and root `docs:*` scripts
- [x] **T2** (S2) | route: inline | commit: `463ee475` — Create `.agents/skills/nivo-docs/` skill, update `.agents/rules/documentation-standards.md`, register in `AGENTS.md`
- [x] **T3** (S3) | route: inline | commit: `530c1c20` — Update `README.md`, module READMEs, and `ARCHITECTURE.md`
- [x] **T4** (S4) | route: delegated (`ae66ef6e-1b61-4a50-8f24-b31d3c5a231e`, Writer trigger: parallelism) | commit: `6dc27083`, `825943fb`, `29294efe` — Complete `apps/api` Javadoc and OpenAPI/Scalar annotations
- [x] **T5** (S5) | route: delegated (`9c2db1cf-4814-479b-9628-a5320f4a4d5c`, Writer trigger: parallelism) | commit: `19c0e6f8`, `b3167cc7` — Complete `libs/design-system` TSDoc + Storybook autodocs and `apps/web` TSDoc
- [x] **T6** (S6) | route: inline | commit: n/a (AFFiNE workspace `3e00d2aa-178d-4a9d-b460-5e9a52bf0b69`) — Create AFFiNE `Nivo` workspace, 6 docs, Mermaid diagrams, and 23-node Edgeless mindmap

## Log

- **L1 (Original Request):** "cambiemos el enfoque de ANC-89 la idea es mejorar la documentacion del codigo usando las opciones que tiene cada lenguaje y una documentacion global, de paso prepara un worktree para esto"
- **L2 (Plan Request):** "dale prepara el plan de implementacion tambien prepare skills para documentar cuando los cambios esten aprobados, usa la memoria en engram para obtener un contexto"
- **L3 (Scope Update):** "la docuementacion general debe ir dentro de affine en un workspace dedicado a Nivo, tambien me gustaria añadir diagramas sobre el proyecto para tener un mejor vicion de arquictetura, por ultimo tambien me gustaria actualizar el readme que esta desactualizado"
- **L4 (Approval):** "[Approved] implementation_plan.md"
