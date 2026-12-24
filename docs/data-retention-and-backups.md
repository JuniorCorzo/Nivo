# Data Retention, Sentry PII Filtering, and PostgreSQL Backup Rotation

This document defines Nivo's operational policy for Sentry observability retention, PII scrubbing across web and API runtimes, and PostgreSQL backup rotation/restore drills (ANC-134).

## 1. Sentry Retention & PII Filtering

### Target Retention

- **Event & Error Retention:** **90 days** (set in Sentry Organization / Project Settings; SDK options do not control server-side retention).
- **Trace Sample Rate:** `0.2` in production (`SENTRY_TRACES_SAMPLE_RATE=0.2`).
- **Default PII Collection:** Explicitly **disabled** (`SENTRY_SEND_DEFAULT_PII=false`).

### Environment Variables

| Variable                    | Default (API `application.yaml`) | Purpose                                                     |
| :-------------------------- | :------------------------------- | :---------------------------------------------------------- |
| `SENTRY_DSN`                | `""` (disabled)                  | Sentry project DSN (web and API).                           |
| `SENTRY_AUTH_TOKEN`         | `""`                             | Build-time source map / release upload token.               |
| `SENTRY_ENVIRONMENT`        | `${SPRING_PROFILES_ACTIVE:prod}` | Environment tag (`production`, `staging`, `development`).   |
| `SENTRY_TRACES_SAMPLE_RATE` | `0.2`                            | Performance trace sampling rate (0.0–1.0).                  |
| `SENTRY_SEND_DEFAULT_PII`   | `false`                          | Disables automatic IP, header, cookie, and user collection. |

> **Manual Dashboard Actions Required (Sentry UI):**
>
> 1. **Organization Settings → General Settings → Data Retention:** verify/set retention to **90 days** (subject to plan limits).
> 2. **Project Settings → Security & Privacy:** enable **Data Scrubbing**, **Use Default Scrubbers**, and **Prevent Storing of IP Addresses**.
> 3. **Project Settings → Security & Privacy → Advanced Datascrubber:** add custom rules for Colombian license plates (`\b[A-Z]{3}[\s-]?(?:\d{3}|\d{2}[A-Z])\b`), `plate`, `placa`, `license_plate`, `cedula`, `documento`, `telefono`, `celular`.
> 4. **Project Settings → Inbound Filters:** keep filters enabled for localhost/browser extensions/legacy browsers where applicable.

### Code-Level PII Scrubbing Checklist

| Surface                         | File                                                                                                       | Guarantees                                                                                                                                                  |
| :------------------------------ | :--------------------------------------------------------------------------------------------------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Backend SDK init & hooks        | `apps/api/src/main/java/dev/angelcorzo/nivo/infrastructure/entrypoint/rest/security/config/SentryConfig.java` | `send-default-pii: false`; `beforeSend` and `beforeBreadcrumb` drop `user`, cookies, auth headers, redact sensitive keys, and scrub emails/phones/plates. |
| Backend JWT scope               | `CustomJwtAuthenticationConverter.java`                                                                    | Does not attach `userId` or `tenantId` to the Sentry scope.                                                                                                 |
| Backend defaults                | `apps/api/src/main/resources/application.yaml`                                                             | `sentry.send-default-pii: ${SENTRY_SEND_DEFAULT_PII:false}` and `traces-sample-rate: 0.2`.                                                                  |
| Frontend SDK init & hooks       | `apps/web/src/app/core/monitoring/sentry.config.ts`                                                        | `beforeSend` and `beforeBreadcrumb` drop `user`, cookies, auth headers, redact sensitive keys, and scrub emails/phones/plates.                              |
| Backend unit test coverage      | `SentryConfigTest.java`                                                                                    | Verifies hooks registration, `sendDefaultPii`, and scrubbing of user, request, message, exceptions, extras, and breadcrumbs.                                |
| Frontend unit test coverage     | `sentry.config.spec.ts`                                                                                    | Verifies `beforeSend`/`beforeBreadcrumb` registration and scrubbing of user, request, message, exceptions, extra, and breadcrumbs.                          |

## 2. PostgreSQL Backup Rotation Policy

### Schedule & Retention Tiers

| Tier    | Frequency           | Format                         | Retention | Purpose                                       |
| :------ | :------------------ | :----------------------------- | :-------- | :-------------------------------------------- |
| Daily   | Every day 02:00 UTC | `pg_dump -F c` (custom format) | **14 days** | Fast operational rollback and recent recovery |
| Weekly  | Sunday 03:00 UTC    | `pg_dump -F c` (custom format) | **4 weeks** | Point-in-time recovery beyond 2 weeks         |
| Monthly | 1st of month 04:00 UTC | `pg_dump -F c` (custom format) | **6 months** | Audit and disaster recovery baseline          |

> **Note:** `docs/deployment-homelab.md` documents the baseline `backup.sh` script for Docker Compose (`nivo_database`). Extend cron/storage with separate `daily/`, `weekly/`, and `monthly/` prefixes and matching `find -mtime` pruning rules.

### Encryption at Rest & Access Control

- **Encrypt off-host backups** before upload (recommended: `age` or `gpg --symmetric --cipher-algo AES256`, or encrypted object storage such as S3/R2/Backblaze B2 with SSE-KMS/SSE-S3).
- Store backup decryption keys **separately** from the database host and backup bucket (e.g., password manager / secrets vault).
- Restrict local backup directory permissions to `chmod 700 /backups/nivo` and dump files to `chmod 600`.
- Never commit `.env` files, database dumps, or encryption keys to Git.

### Restore Drill Checklist (Quarterly)

1. Provision an isolated PostgreSQL 18 + PostGIS 3.7 container/database (never test over production).
2. Download and decrypt the latest **daily** or **weekly** `.dump` archive.
3. Restore with `pg_restore --clean --if-exists --no-owner -d nivo_restore <archive.dump>`.
4. Verify schema and extensions: `\dn` includes `nivo`, `SELECT PostGIS_Version();` succeeds.
5. Verify table counts and latest Flyway migration in `nivo.flyway_schema_history`.
6. Record drill date, archive timestamp, restore duration, and operator in ops notes; destroy the temporary restore instance afterward.

### Interaction with 30-Day Soft-Delete & ARCO Requests

- **Active Database:** Deleted records follow Nivo's soft-delete/retention window (30 days before permanent purge where applicable).
- **ARCO Deletion Requests (Access, Rectification, Cancellation, Opposition):**
  - Execute logical deletion/anonymization in the live PostgreSQL database within the legal SLA.
  - **Do not rewrite historical immutable backups.** Encrypted backups naturally expire per the rotation schedule above (max 6 months for monthly archives).
  - Document any restore event: if a backup older than an ARCO fulfillment date is ever restored for disaster recovery, **re-apply the deletion/anonymization log before re-opening traffic**.
  - Inform the requesting user that erasure in live systems is immediate (or within SLA) and copies inside encrypted disaster-recovery backups expire automatically according to the rotation window.
