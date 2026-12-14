# TypeScript, Angular & Storybook Documentation Standards

## Scope

- **`libs/design-system/src/lib/**`**: 100% of public API exported through `src/public-api.ts` (components, directives, pipes, signal `input()` / `output()`, token utilities, public types) + Storybook stories.
- **`apps/web/src/app/{core,shared,features}/**`**: Services, signal stores, route guards, HTTP interceptors, shared pipes/directives/utilities, and feature container components.
- **Excluded**: Auto-generated OpenAPI client under `apps/web/src/app/core/api/generated/` and `*.spec.ts` files.

## TSDoc / JSDoc Rules

- Use standard TSDoc block comments (`/** ... */`) on exported classes, functions, interfaces, type aliases, and public component signals/methods.
- Document `@param`, `@returns`, and `@example` where usage is non-obvious.
- For Angular components, describe the component's responsibility and document public `input()`, `model()`, and `output()` properties inline with `/** ... */` so both IDE hover and Storybook `argTypes` pick them up.
- Avoid redundant comments on private helpers or self-explanatory properties.

## Storybook Autodocs (`libs/design-system`)

- Every public component in `libs/design-system` should have a colocated `*.stories.ts` file.
- Include `tags: ['autodocs']` in the `Meta` object so Storybook generates the Docs page automatically.
- Provide clear `argTypes` descriptions and realistic Nivo parking-domain examples (slots, tickets, rates, statuses).

## Verification

```bash
# TypeDoc validation for apps/web
pnpm run docs:web

# Storybook static build for libs/design-system
pnpm --filter @nivo-sass/design-system build-storybook

# Formatting check across TS sources
pnpm run format:check
```
