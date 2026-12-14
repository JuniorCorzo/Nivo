# Global Docs, AFFiNE `Nivo` Workspace & `README.md` Standards

## Two-Tier Ownership

| Location | Responsibility | Audience |
|---|---|---|
| **AFFiNE `Nivo` Workspace** | General project documentation, system architecture deep-dives, business flows, ER/C4/sequence diagrams, onboarding & ops playbooks | Engineers, architects, product stakeholders |
| **Root `README.md` & Module READMEs** | Fast repo entry point: prerequisites, quick path, verified ports/scripts, current stack versions, links to AFFiNE `Nivo` workspace and native doc commands | Developers cloning or navigating the monorepo |
| **`ARCHITECTURE.md`** | Concise repo-level architecture summary + high-level Mermaid diagram pointing to the AFFiNE `Nivo` workspace for deep dives | GitHub / code-first readers |

## AFFiNE `Nivo` Workspace Structure

Workspace ID: `3e00d2aa-178d-4a9d-b460-5e9a52bf0b69` ([Open in AFFiNE](https://affine.angelcorzo.dev/workspace/3e00d2aa-178d-4a9d-b460-5e9a52bf0b69))

Maintain 6 top-level sections in the dedicated `Nivo` workspace:
1. `00 · Home & Navigation`
2. `01 · System Architecture` (C4 Context/Container, Monorepo Boundaries, Clean Architecture)
3. `02 · Core Domain & Flows` (Multi-Tenant Auth, Check-in/Check-out & Pricing Engine, Real-Time SSE & Redis/Caffeine Cache)
4. `03 · Database & Migrations` (ER Diagram synced with Flyway migrations, PostGIS conventions)
5. `04 · Frontend & Design System` (Angular Signals architecture, OKLCH tokens, Storybook)
6. `05 · Operations, Dev Setup & Deployment` (`./dev.sh`, worktrees, Docker/Podman, Traefik/Dokploy, Prometheus/Grafana/Sentry)

## Diagram & Markdown Rules

- Follow `cognitive-doc-design`: lead with the answer, use tables/checklists, keep sections scannable.
- **AFFiNE native diagrams (preferred):** Build architecture and flow diagrams natively on each doc's **Edgeless** canvas via `add_surface_elements` (rounded `rect` with `radius: 0.1`, `color: "#fafafa"`, orthogonal connectors `mode: 1`, Nivo semantic HEX fills/strokes: Web `#172554`/`#3b82f6`, API `#052e16`/`#22c55e`, Data `#2e2308`/`#eab308`, Security `#2e1114`/`#ef4444`, Ops `#27272a`/`#71717a`, Neutral `#18181b`/`#a1a1aa`). Avoid Mermaid blocks in AFFiNE pages due to AFFiNE's `<foreignObject>` CSS layout distortion.
- **GitHub Markdown Mermaid (`ARCHITECTURE.md`, `DATABASE_MODEL.md`):** Quote subgraph titles and node labels containing parentheses/special chars, and include `'flowchart': { 'htmlLabels': false }` + Nivo dark `themeVariables` + `linkStyle default stroke:#a1a1aa,stroke-width:1.5px,fill:none`.
- **Source of truth**: Always verify versions and commands against `package.json`, `apps/api/build.gradle`, `apps/web/package.json`, `libs/design-system/package.json`, and `deployment/compose.yaml` before updating docs.
- **Formatting**: Surround headings and lists with blank lines; verify all relative links resolve to real files.
