# Java Javadoc & OpenAPI / Scalar Standards (`apps/api`)

## Scope

Apply to `apps/api/src/main/java/dev/angelcorzo/nivo/**`:
- **Domain (`domain/model`, `domain/usecase`)**: Class-level purpose, domain invariants, multi-tenant guarantees, and public method contracts (`@param`, `@return`, `@throws`).
- **Entry Points (`infrastructure/entrypoint/rest`)**: Controller class Javadoc + complete Springdoc OpenAPI annotations (`@Tag`, `@Operation`, `@ApiResponses`, `@Parameter`, `@Schema` on request/response records).
- **Driven Adapters & Config (`infrastructure/adapter`, `infrastructure/security`, `config`)**: Class-level responsibility, caching/eviction semantics, transaction boundaries, and security filter ordering.

## Javadoc Rules

- Use valid Java 25 Javadoc compatible with `-Xdoclint:all,-missing`.
- Prefer `{@link ClassName}` or `{@link ClassName#method}` only when the target is imported or fully qualified; never leave broken `{@link}` references.
- Escape HTML entities (`&lt;`, `&gt;`, `&amp;`) or wrap code tokens in `{@code ...}`.
- Keep Javadocs concise: explain **why** and **contract/invariants**, not line-by-line narration.
- Do not add Javadoc to trivial private helpers or Lombok-generated getters/setters unless an invariant is non-obvious.

## OpenAPI / Scalar Rules

- Every `@RestController` has `@Tag(name = "...", description = "...")`.
- Every handler method has `@Operation(summary = "...", description = "...")` and `@ApiResponses` covering success and expected domain error codes (`400`, `401`, `403`, `404`, `409`).
- Request/response records exposed by controllers use `@Schema(description = "...", example = "...")` so both Scalar UI (`/api/scalar`) and `ng-openapi-gen` (`apps/web/src/app/core/api/generated/`) inherit accurate docs.
- Never change HTTP paths, status codes, field names, or JSON shapes during a docs-only PR.

## Verification

```bash
./apps/api/gradlew -p apps/api spotlessCheck javadoc
```

Run `./apps/api/gradlew -p apps/api test` whenever annotations or imports were touched.
