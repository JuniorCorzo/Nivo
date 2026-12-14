# Nivo Architecture Overview

Nivo is a multi-tenant SaaS parking management platform structured as a PNPM + Gradle monorepo. Full system narratives, business sequence diagrams, and operational playbooks live in the dedicated [**AFFiNE `Nivo` workspace**](https://affine.angelcorzo.dev/workspace/3e00d2aa-178d-4a9d-b460-5e9a52bf0b69); this file provides the code-first architectural map.

## System Context

```mermaid
%%{init: {'theme': 'base', 'flowchart': { 'htmlLabels': false, 'padding': 16, 'nodeSpacing': 36, 'rankSpacing': 52, 'curve': 'basis' }, 'themeVariables': { 'darkMode': true, 'fontFamily': 'Inter, sans-serif', 'fontSize': '13px', 'background': '#09090b', 'primaryColor': '#18181b', 'primaryTextColor': '#fafafa', 'primaryBorderColor': '#52525b', 'lineColor': '#a1a1aa', 'textColor': '#fafafa', 'edgeLabelBackground': '#18181b' }}}%%
flowchart LR
  operator("Parking Operator\nAdmin"):::actor --> web("Nivo Web\nAngular 22 · Signals"):::web
  driver("Driver\nPublic QR Ticket"):::actor --> web
  web -->|"REST / SSE / WS (OpenAPI 3)"| api("Nivo API\nJava 25 · Spring Boot 4.2"):::api
  web -.-> ds("Design System\n@nivo-sass/design-system"):::web
  api --> db("PostgreSQL 18\nPostGIS · Flyway"):::data
  api --> cache("Redis 8\nCache & Lua Rate Limit"):::data
  api --> obs("Observability\nPrometheus · Grafana · Sentry"):::ops

  classDef actor fill:#18181b,stroke:#a1a1aa,color:#fafafa,stroke-width:1.5px
  classDef web fill:#172554,stroke:#3b82f6,color:#fafafa,stroke-width:1.5px
  classDef api fill:#052e16,stroke:#22c55e,color:#fafafa,stroke-width:1.5px
  classDef data fill:#2e2308,stroke:#eab308,color:#fafafa,stroke-width:1.5px
  classDef ops fill:#27272a,stroke:#71717a,color:#fafafa,stroke-width:1.5px
  linkStyle default stroke:#a1a1aa,stroke-width:1.5px,fill:none
```

## Monorepo Layout

| Path | Stack | Responsibility |
|---|---|---|
| [`apps/api`](apps/api/README.md) | Java 25, Spring Boot 4.2, Spring Security 7, Flyway, Springdoc/Scalar | Single-module Clean Architecture backend, multi-tenant isolation, pricing engine, REST & SSE APIs |
| [`apps/web`](apps/web/README.md) | Angular 22, TypeScript 6, Signals, TanStack Table, Tailwind CSS v4 | Operator cockpit, live slot grid, check-in/out modals, public QR ticket view |
| [`libs/design-system`](libs/design-system/README.md) | Angular 22, OKLCH Tokens, Storybook 10, `ng-packagr` | Reusable standalone UI components and semantic design tokens |
| [`database/`](database/DATABASE_MODEL.md) | PostgreSQL 18, PostGIS | Schema reference alongside Flyway migrations in `apps/api/src/main/resources/db/migration/` |
| `deployment/` | Docker / Podman Compose, Traefik, Prometheus, Grafana | Local dev, E2E, and production container orchestration |

## Backend Clean Architecture (`apps/api`)

`apps/api` uses a single Gradle module (`dev.angelcorzo.nivo`) enforced by ArchUnit tests:

```mermaid
%%{init: {'theme': 'base', 'flowchart': { 'htmlLabels': false, 'padding': 16, 'nodeSpacing': 36, 'rankSpacing': 52, 'curve': 'basis' }, 'themeVariables': { 'darkMode': true, 'fontFamily': 'Inter, sans-serif', 'fontSize': '13px', 'background': '#09090b', 'primaryColor': '#18181b', 'primaryTextColor': '#fafafa', 'primaryBorderColor': '#52525b', 'lineColor': '#a1a1aa', 'textColor': '#fafafa', 'edgeLabelBackground': '#18181b' }}}%%
flowchart TD
  ep("infrastructure.entrypoint\n16 REST/SSE + WebSocket + Advice"):::web --> uc("domain.usecase\nBusiness Orchestration"):::api
  sec("infrastructure.security\nJWT · RSA · TenantContext · RateLimit"):::sec --> ep
  uc --> dm("domain.model\nEntities · Value Objects · Gateways"):::api
  ad("infrastructure.adapter\nJPA · PostGIS · Redis · Brevo Mail"):::data --> dm
  cfg("config\nSpring Wiring · Flyway · Scalar"):::ops --> uc
  cfg --> ad

  classDef web fill:#172554,stroke:#3b82f6,color:#fafafa,stroke-width:1.5px
  classDef api fill:#052e16,stroke:#22c55e,color:#fafafa,stroke-width:1.5px
  classDef data fill:#2e2308,stroke:#eab308,color:#fafafa,stroke-width:1.5px
  classDef sec fill:#2e1114,stroke:#ef4444,color:#fafafa,stroke-width:1.5px
  classDef ops fill:#27272a,stroke:#71717a,color:#fafafa,stroke-width:1.5px
  linkStyle default stroke:#a1a1aa,stroke-width:1.5px,fill:none
```

- **Domain (`domain.model`, `domain.usecase`)**: Zero Spring or JPA dependencies; owns entities, value objects, domain exceptions, pricing stages, and repository gateway interfaces. All `*UseCase` classes enforce immutable `final` fields via ArchUnit.
- **Infrastructure (`infrastructure.adapter`, `infrastructure.entrypoint`, `infrastructure.security`)**: Implements gateways (PostgreSQL/PostGIS, Redis 8 caching decorators, Brevo email, ePayco payments), exposes 18 entrypoint classes (16 REST/SSE controllers, WebSocket `PaymentEventController`, `ExceptionHandlerController`) documented via Springdoc/Scalar, and enforces RSA-2048 JWT, `TenantOwnershipValidator`, AES-256-GCM, and Redis Lua rate limiting (`/api/public/**`).
- **Config (`config`)**: Bean wiring, Java 25 Virtual Threads, HikariCP/JPA configuration, Flyway migrations, and observability.

## Frontend & Contract Flow (`apps/web` + `libs/design-system`)

- **Module Layers**: `core/` (`api/generated`, auth/RBAC guards, HTTP interceptors, services, mappers), `layouts/` (`LayoutComponent`, `LayoutMinimal`), `features/` (9 lazy-loaded domains: `landing`, `auth`, `public-ticket`, `dashboard`, `operations`, `tickets`, `parking`, `slots`, `rates`, `users`), `shared/` (TanStack `data-table`, INTT plate/phone directives, pipes), and `@nivo-sass/design-system` (15 standalone UI groups).
- **Enforced Boundaries (`.dependency-cruiser.cjs`)**: `libs/design-system ↛ apps/`, `core/ ↛ features/`, `shared/ ↛ features/` (`pnpm run check:deps`).
- **OpenAPI Contract Sync**: Backend controllers expose `/api/v3/api-docs` (rendered interactively at `/api/scalar`); `apps/web` runs `pnpm --filter web generated:api` (`ng-openapi-gen`) to keep TypeScript models and HTTP helpers in sync.
- **State & UI**: Standalone components with `OnPush` change detection, Angular Signals (`signal`, `computed`, `linkedSignal`, `resource`), and `@nivo-sass/design-system` OKLCH tokens.

## Quality & Documentation Commands

| Purpose | Command |
|---|---|
| Backend Javadoc | `pnpm run docs:api` |
| Frontend TypeDoc | `pnpm run docs:web` |
| Design System Storybook | `pnpm run docs:design-system` |
| Monorepo Format Check | `pnpm run format:all:check` |
| Backend Tests & ArchUnit | `./apps/api/gradlew -p apps/api test` |
| Frontend Unit Tests | `pnpm --filter web test --watch=false` |
