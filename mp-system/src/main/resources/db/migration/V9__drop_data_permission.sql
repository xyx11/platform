-- Remove the non-enforcing legacy data-permission feature.
DELETE rm FROM sys_role_menu rm
INNER JOIN sys_menu m ON rm.menu_id = m.menu_id
WHERE m.path LIKE '/system/data-permission%'
   OR m.permission LIKE 'system:data-permission%';

DELETE FROM sys_menu
WHERE path LIKE '/system/data-permission%'
   OR permission LIKE 'system:data-permission%';

DROP TABLE IF EXISTS sys_data_permission;
