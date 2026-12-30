# Command execution module (removed)

The command console was a product/security mistake: it exposed
`POST /system/command/execute` which ran arbitrary `/bin/sh -c` input.

Phase 0 removed the execute endpoint and shell implementation. Phase 2 removes
the remaining read-only controller/service/entity/mapper and the frontend view
and API. The `sys_command_log` table remains in V1 for compatibility; drop it
in a later migration once existing customers are migrated.

Do not restore this module. If an ops console is needed, build an allowlisted,
non-shell action service with admin-only permission and full audit.
