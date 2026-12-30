-- v1 is private single-tenant; remove the unfinished tenant/tenant-package feature.
DELETE rm FROM sys_role_menu rm
INNER JOIN sys_menu m ON rm.menu_id = m.menu_id
WHERE m.path LIKE '/system/tenant%' OR m.permission LIKE 'system:tenant%';

DELETE FROM sys_menu
WHERE path LIKE '/system/tenant%' OR permission LIKE 'system:tenant%';

DROP TABLE IF EXISTS sys_tenant_package;
DROP TABLE IF EXISTS sys_tenant;
