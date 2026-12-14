# Nivo Web - Frontend Application

Multi-tenant web dashboard and operational interface for Nivo Parking Management, built with **Angular 22**, **Signals reactivity**, **TanStack Table**, and **Tailwind CSS v4**.

## Quick Path

### 1. Prerequisites

- **Node.js 26+** and **PNPM 12+**
- Backend API running at `http://localhost:8080/api`

### 2. Run Locally

```bash
# From apps/web directory:
pnpm run start

# Or from monorepo root:
pnpm run dev:web
```

Open [http://localhost:4200](http://localhost:4200) in your browser.

---

## Tech Stack & Core Libraries

- **Framework**: **Angular 22** (`@angular/core: ^22.3.2`) with Standalone Components and strict `OnPush` change detection.
- **Reactivity**: Modern Angular Signals (`signal`, `computed`, `linkedSignal`, `resource`).
- **Styling**: **Tailwind CSS v4** (`@tailwindcss/postcss`) coupled with `@nivo-sass/design-system` tokens and components.
- **Data Tables**: **@tanstack/angular-table** for high-performance server-side & client-side filtering, sorting, and pagination.
- **Icons & UI Assets**: `@ng-icons/lucide` and `@ngxpert/hot-toast` notifications.
- **Spatial / Maps**: Leaflet (`leaflet: 1.9.4`) for parking facility layouts and spatial slot representation.
- **API Client Generation**: `ng-openapi-gen` generating typed Angular HTTP services and models directly from the backend OpenAPI 3 contract.
- **Testing**:
  - Unit Tests: **Vitest** (`vitest: ^5.1.2`) + **Happy-DOM** for instant feedback loops.
  - End-to-End: **Playwright** (`@playwright/test: ^1.65.2`) for cross-browser integration journeys.
- **Code Quality**: Ultracite, Oxlint (`oxlint: ~1.97.0`), and Oxfmt (`oxfmt: ~0.66.0`).

---

## Directory Structure

```
src/app/
├── core/                        # Singleton Services & Infrastructure
│   ├── api/                     # Generated OpenAPI client services and models (ng-openapi-gen)
│   ├── guards/                  # Route guards (AuthGuard, TenantGuard)
│   ├── http/                    # HTTP interceptors (JWT bearer token, X-Tenant-Id header, error handling)
│   ├── models/                  # Core frontend models and state types
│   ├── monitoring/              # Sentry initialization and tracing configuration
│   └── services/                # Global services (AuthService, PublicTicketService, TenantService)
├── features/                    # Domain Features
│   ├── auth/                    # Login, user registration, password recovery flows
│   ├── dashboard/               # Operational metrics, occupancy graphs, comparative KPI summaries
│   ├── operations/              # Real-time slot management, active tickets, live facility monitor
│   ├── parking/                 # Parking lot creation, zone configuration, operating hours
│   ├── public-ticket/           # Driver-facing mobile view accessible via QR code scan
│   ├── rates/                   # Dynamic pricing rules (hourly, minute, vehicle-type, 0% IVA resolution)
│   ├── slots/                   # Parking space inventory, TanStack table filtering/search, status toggles
│   ├── tickets/                 # Ticket lifecycle, check-in/out modals, unplated vehicles, photo capture
│   └── users/                   # Tenant operator and role management
├── layouts/                     # Shell layouts
│   ├── layout/                  # Main authenticated application shell with sidebar & navigation
│   └── layout-minimal/          # Minimal layout for public ticket view and authentication pages
└── shared/                      # Reusable components, pipes, directives, and utilities
```

---

## Available Commands

| Command | Purpose |
| --- | --- |
| `pnpm run start` | Start Angular development server at `http://localhost:4200` |
| `pnpm run build` | Compile production build into `dist/web` |
| `pnpm run watch` | Build with watch mode in development configuration |
| `pnpm run generated:api` | Regenerate TypeScript API client from OpenAPI spec (`ng-openapi-gen.json`) |
| `pnpm run test` | Run fast unit tests using Vitest and Happy-DOM |
| `pnpm run test:e2e` | Run Playwright end-to-end tests across headless browsers |
| `pnpm run test:e2e:chromium` | Run Playwright tests targeting Chromium exclusively |
| `pnpm run check` | Run linter and formatting diagnostics (`ultracite check`) |
| `pnpm run fix` | Automatically fix linting and style errors (`ultracite fix`) |
| `pnpm run docs:web` (root) | Generate TypeDoc HTML documentation (`apps/web/docs/api`) |

---

## API Client Synchronization

When backend endpoints or DTO records change in `apps/api`:

1. Ensure the backend is running with OpenAPI enabled (`http://localhost:8080/api/v3/api-docs`).
2. Run the generator script:
   ```bash
   pnpm run generated:api
   ```
3. Generated services and models will be updated inside `src/app/core/api/`.
