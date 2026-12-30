# mp-auth module (merged into mp-system)

Phase 1 merges authentication into the single modular-monolith host (`mp-system`).
`AuthController`, `AuthService` and the auth DTOs were moved to:

    mp-system/src/main/java/com/micro/platform/auth/

The remaining module is kept here only as reference (old configs, duplicate
entities/mappers, application yml and Dockerfile). It is no longer in the Maven
reactor and must not be built.

Why: v1 is a private single-tenant product with one deployable. Keeping a
second auth service would duplicate entities/mappers against the same database
and add a network hop with no benefit.
