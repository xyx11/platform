# Phase 0 parking lot (2026-11-28)

This directory holds code that was **not part of the buildable baseline** when the
product direction was fixed to:

- private / single-tenant delivery first,
- one vertical workflow scenario,
- modular monolith (not microservices for v1).

Everything here was untracked work-in-progress. It was moved out of
`mp-system/src/**` so the backend can compile again. Nothing was deleted.

## What is parked

- `data-permission-v2` cluster: `DataPermission*`, `SysDataPermissionRule*`,
  `SysDataPermissionProcess*`, `ExpressionValidation*`, `TestDataPermissionRule*`,
  the `plugin/` package, `util/DataPermissionRuleUtil`, and its test.
  It references missing RuoYi-style base classes (`BaseController`, `AjaxResult`,
  `TableDataInfo`) and a non-existent `RedisCache` abstraction; it never compiled.
- `health/` and `HealthController`: custom `HealthIndicator` beans. Actuator already
  provides health endpoints; this half-migrated set was not in the baseline.
- `Application.java`: duplicate `@SpringBootApplication` next to `SystemApplication`.
  Two main classes make `spring-boot-maven-plugin` unable to choose one.

## How to restore

Move the files back under `mp-system/src/...` preserving their relative path, then
make them compile against the real common module. Do not restore the duplicate
`Application.java`; the single entry point is `SystemApplication`.

The data-permission feature will be re-designed after the tenancy model is chosen
(private single-tenant vs SaaS row-level). See `docs/adr/0001-*`.
