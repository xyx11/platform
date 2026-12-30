# Tenant module (removed for v1)

v1 is private single-tenant: each customer gets its own database. The previous
tenant/tenant-package code was not functional (core tables had no tenant_id,
TenantContext was never cleared, the MyBatis tenant plugin was disabled).

Archived here for reference. Do not restore it for v1. If SaaS is attempted
later, redesign tenancy from scratch (schema, context lifecycle, indexes, tests).
