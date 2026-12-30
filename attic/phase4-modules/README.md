# mp-job / mp-generator (excluded from v1)

v1 ships one process (`mp-system`). Scheduled-job and code-generator services are
not part of the v1 product surface:

- `mp-job` duplicated scheduling concerns and still depended on Nacos.
- `mp-generator` is an internal developer tool, not a customer-facing feature.

Archived to keep the v1 reactor to `mp-common` + `mp-system`. The `sys_job*`
tables remain in V1 for compatibility; they can be removed in a later migration.
The corresponding frontend views were archived under `mp-vue-views-*`.
