# Legacy data-permission / DataScope (archived for v1)

This code was a CRUD UI plus an unregistered `DataScopeInterceptor`; it never
participated in real SQL filtering. Keeping it made the product look like it had
row-level permissions when it did not.

v1 removes it. v0.2 should redesign data permissions on top of the RBAC model
with a registered MyBatis interceptor, explicit table/column policies and tests.
