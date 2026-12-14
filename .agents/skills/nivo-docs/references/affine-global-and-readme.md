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
- **Mermaid safety**: Always quote subgraph titles and node labels containing parentheses, slashes, or special characters (e.g., `api["Spring Boot API (Java 25)"]`).
- **Mermaid Nivo dark theme (AFFiNE & GitHub)**: Always include `'flowchart': { 'htmlLabels': false, 'padding': 16, 'nodeSpacing': 36, 'rankSpacing': 52, 'curve': 'basis' }` (prevents AFFiNE `<foreignObject>` text-shift and oversized boxes) plus `'theme': 'base'` with Nivo Zinc/semantic `themeVariables` and `linkStyle default stroke:#a1a1aa,stroke-width:1.5px,fill:none` (prevents black-filled curves). Use rounded nodes `("Title\nSubtitle")` with `\n` line breaks. Map layers to Nivo semantic tokens: Web/Info (`#172554`/`#3b82f6`), API/Success (`#052e16`/`#22c55e`), Data/Warning (`#2e2308`/`#eab308`), Security/Destructive (`#2e1114`/`#ef4444`), Ops/Zinc (`#27272a`/`#71717a`).
- **Source of truth**: Always verify versions and commands against `package.json`, `apps/api/build.gradle`, `apps/web/package.json`, `libs/design-system/package.json`, and `deployment/compose.yaml` before updating docs.
- **Formatting**: Surround headings and lists with blank lines; verify all relative links resolve to real files.
