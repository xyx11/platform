-- Remove the command-execution module menus and table.
-- The backend/frontend module was archived in Phase 2; this migration cleans existing databases.
DELETE rm FROM sys_role_menu rm
INNER JOIN sys_menu m ON rm.menu_id = m.menu_id
WHERE m.path = '/system/command' OR m.permission LIKE 'system:command:%';

DELETE FROM sys_menu
WHERE path = '/system/command' OR permission LIKE 'system:command:%';

DROP TABLE IF EXISTS sys_command_log;
