-- V19: 数据权限规则的读写接口需要可配置的按钮权限。
-- V9 删除了旧的未执行数据权限菜单；V16 恢复了规则表，但没有恢复菜单定义。
-- 与 V18 一样只补定义，不向任何普通角色默认授权。
INSERT IGNORE INTO `sys_menu`
  (`menu_id`,`parent_id`,`menu_name`,`path`,`component`,`permission`,`type`,`icon`,`sort`,`visible`,`status`,`create_time`,`deleted`)
VALUES
  (6200, 0, '数据权限', '/system/data-permission', 'system/data-permission/index', 'system:data-permission:query', 2, 'Lock', 18, 1, 1, NOW(), 0),
  (6201, 6200, '新增规则', '', '', 'system:data-permission:add', 3, '', 1, 1, 1, NOW(), 0),
  (6202, 6200, '修改规则', '', '', 'system:data-permission:edit', 3, '', 2, 1, 1, NOW(), 0),
  (6203, 6200, '删除规则', '', '', 'system:data-permission:remove', 3, '', 3, 1, 1, NOW(), 0);
