# Local Development Setup Guide

This guide explains how to set up, build, and run **Nivo** locally on your workstation. For production deployment and the full filterable environment variables catalog, see [**05 · Operations, Dev Setup & Deployment**](https://affine.angelcorzo.dev/workspace/3e00d2aa-178d-4a9d-b460-5e9a52bf0b69/DKpT6wmRFY) in AFFiNE.

---

## 1. Prerequisites

Ensure the following runtimes and tools are installed:

- **Node.js** + **PNPM 12.23+** (`packageManager: pnpm@12.23.0`)
- **Java Development Kit (JDK) 25** (Eclipse Temurin or compatible OpenJDK)
- **Podman** or **Docker** with Compose plugin (runs PostGIS 18, Redis 8, Prometheus, and Grafana)
- **OpenSSL CLI** (for generating local AES-256 and RSA-2048 keys)

---

## 2. Step-by-Step Setup

### Step 1: Install Workspace Dependencies

```bash
pnpm install
```

### Step 2: Configure Environment Files

Copy `.env.example` to `.env` (and `deployment/.env.example` to `deployment/.env` if running full compose), then generate a 256-bit Base64 value for `AES_SECRET_KEY`:

```bash
cp .env.example .env
openssl rand -base64 32
```

### Step 3: Generate Local RSA-2048 JWT Keys

Generate development RSA keys for JWT signing and verification:

```bash
mkdir -p apps/api/src/main/resources/keys
openssl genrsa -out apps/api/src/main/resources/keys/private.pem 2048
openssl rsa -in apps/api/src/main/resources/keys/private.pem -pubout -out apps/api/src/main/resources/keys/public.pem
```

### Step 4: Launch the Full Local Stack

Start the entire development environment (PostGIS 18, Redis 8, Prometheus, Grafana, API, and Web) with one command:

```bash
./dev.sh
# or
pnpm run dev
```

#### Granular Service Commands

```bash
# Infrastructure only (PostGIS :5432, Redis :6379, Prometheus :9090, Grafana :3000)
pnpm run dev:db
pnpm run dev:db:logs
pnpm run dev:db:down

# Individual apps
pnpm run dev:api            # Spring Boot API (:8080, dev profile)
pnpm run dev:web            # Angular 22 dev server (:4200)
pnpm run dev:design-system  # Storybook 10 (:6006)
```

---

## 3. Local Services & Endpoints

| Service | URL / Port | Notes |
|---|---|---|
| **Nivo Web (Angular 22)** | `http://localhost:4200` | Hot reload via Angular CLI |
| **Nivo API (Spring Boot 4.2)** | `http://localhost:8080/api` | REST, SSE & WebSocket (`dev` profile) |
| **Scalar Interactive API Docs** | `http://localhost:8080/api/scalar` | OpenAPI JSON at `/api/v3/api-docs` |
| **Actuator Health** | `http://localhost:8080/api/actuator/health` | Port `:8081` in production |
| **Design System Storybook** | `http://localhost:6006` | `pnpm run dev:design-system` |
| **PostgreSQL 18 + PostGIS** | `localhost:5432` | Schema `nivo` (`compose.dev.yaml`) |
| **Redis 8** | `localhost:6379` | Cache & Lua rate-limit (`compose.dev.yaml`) |
| **Prometheus** | `http://localhost:9090` | Scrapes API metrics (`compose.dev.yaml`) |
| **Grafana** | `http://localhost:3000` | Anonymous Admin enabled in dev |

---

## 4. SQL, Flyway & Documentation Commands

- In `dev` profile (`application-dev.yaml`), Hibernate SQL logging (`org.hibernate.SQL: DEBUG`) and Flyway debug logs are enabled.
- Validate Flyway migrations against an ephemeral Testcontainer:
  `./apps/api/gradlew -p apps/api validateMigrations`
- Generate native code documentation:
  `pnpm run docs:api` (Javadoc) · `pnpm run docs:web` (TypeDoc) · `pnpm run docs:design-system` (Storybook build) · `pnpm run docs:check`

---

## 5. Troubleshooting

- **Database or Redis connection failure**: Check containers with `podman ps` (or `docker ps`) and inspect logs via `pnpm run dev:db:logs`.
- **Missing Key Error**: Ensure `private.pem` and `public.pem` exist under `apps/api/src/main/resources/keys/`.
- **Port Conflicts**: Ensure ports `4200`, `8080`, `5432`, `6379`, `9090`, and `3000` are free.
