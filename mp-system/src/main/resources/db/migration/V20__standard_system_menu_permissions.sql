-- V20: Flyway 基线一直没有标准系统管理页面的菜单与按钮权限。
-- 空库执行 V1-V19 后，只有工单、通知、工作流、数据权限的权限可被角色管理勾选；
-- 普通角色无法获得用户、角色、菜单、部门、字典等后台页面的权限，管理员则被 "*" 掩盖。
-- 这里只补当前路由和控制器实际使用的权限，不恢复已删除的旧模块或旧 *:list 权限，
-- 并且和 V18/V19 一样不向任何普通角色默认授权。
-- 页面菜单本身承载 query 权限；按钮子节点只放新增、修改、删除等操作权限。
INSERT IGNORE INTO `sys_menu`
  (`menu_id`,`parent_id`,`menu_name`,`path`,`component`,`permission`,`type`,`icon`,`sort`,`visible`,`status`,`create_time`,`deleted`)
VALUES
  (6300, 0, '系统管理', '/system', 'layout', '', 1, 'Setting', 1, 1, 1, NOW(), 0),

  (6301, 6300, '用户管理', '/system/user', 'system/user/index', 'system:user:query', 2, 'User', 1, 1, 1, NOW(), 0),
  (63011, 6301, '用户新增', '', '', 'system:user:add', 3, '', 1, 1, 1, NOW(), 0),
  (63012, 6301, '用户修改', '', '', 'system:user:edit', 3, '', 2, 1, 1, NOW(), 0),
  (63013, 6301, '用户删除', '', '', 'system:user:remove', 3, '', 3, 1, 1, NOW(), 0),

  (6302, 6300, '角色管理', '/system/role', 'system/role/index', 'system:role:query', 2, 'Avatar', 2, 1, 1, NOW(), 0),
  (63021, 6302, '角色新增', '', '', 'system:role:add', 3, '', 1, 1, 1, NOW(), 0),
  (63022, 6302, '角色修改', '', '', 'system:role:edit', 3, '', 2, 1, 1, NOW(), 0),
  (63023, 6302, '角色删除', '', '', 'system:role:remove', 3, '', 3, 1, 1, NOW(), 0),

  (6303, 6300, '菜单管理', '/system/menu', 'system/menu/index', 'system:menu:query', 2, 'Menu', 3, 1, 1, NOW(), 0),
  (63031, 6303, '菜单新增', '', '', 'system:menu:add', 3, '', 1, 1, 1, NOW(), 0),
  (63032, 6303, '菜单修改', '', '', 'system:menu:edit', 3, '', 2, 1, 1, NOW(), 0),
  (63033, 6303, '菜单删除', '', '', 'system:menu:remove', 3, '', 3, 1, 1, NOW(), 0),

  (6304, 6300, '部门管理', '/system/dept', 'system/dept/index', 'system:dept:query', 2, 'OfficeBuilding', 4, 1, 1, NOW(), 0),
  (63041, 6304, '部门新增', '', '', 'system:dept:add', 3, '', 1, 1, 1, NOW(), 0),
  (63042, 6304, '部门修改', '', '', 'system:dept:edit', 3, '', 2, 1, 1, NOW(), 0),
  (63043, 6304, '部门删除', '', '', 'system:dept:remove', 3, '', 3, 1, 1, NOW(), 0),

  (6305, 6300, '字典管理', '/system/dict', 'system/dict/index', 'system:dict:query', 2, 'Collection', 5, 1, 1, NOW(), 0),
  (63051, 6305, '字典新增', '', '', 'system:dict:add', 3, '', 1, 1, 1, NOW(), 0),
  (63052, 6305, '字典修改', '', '', 'system:dict:edit', 3, '', 2, 1, 1, NOW(), 0),
  (63053, 6305, '字典删除', '', '', 'system:dict:remove', 3, '', 3, 1, 1, NOW(), 0),

  (6306, 6300, '岗位管理', '/system/post', 'system/post/index', 'system:post:query', 2, 'Postcard', 6, 1, 1, NOW(), 0),
  (63061, 6306, '岗位新增', '', '', 'system:post:add', 3, '', 1, 1, 1, NOW(), 0),
  (63062, 6306, '岗位修改', '', '', 'system:post:edit', 3, '', 2, 1, 1, NOW(), 0),
  (63063, 6306, '岗位删除', '', '', 'system:post:remove', 3, '', 3, 1, 1, NOW(), 0),

  (6307, 6300, '参数设置', '/system/config', 'system/config/index', 'system:config:query', 2, 'Tools', 7, 1, 1, NOW(), 0),
  (63071, 6307, '参数新增', '', '', 'system:config:add', 3, '', 1, 1, 1, NOW(), 0),
  (63072, 6307, '参数修改', '', '', 'system:config:edit', 3, '', 2, 1, 1, NOW(), 0),
  (63073, 6307, '参数删除', '', '', 'system:config:remove', 3, '', 3, 1, 1, NOW(), 0),

  (6308, 6300, '操作日志', '/system/log', 'system/log/index', 'system:log:query', 2, 'Document', 8, 1, 1, NOW(), 0),
  (63081, 6308, '日志删除', '', '', 'system:log:remove', 3, '', 1, 1, 1, NOW(), 0),

  (6309, 6300, '登录日志', '/system/loginlog', 'system/loginlog/index', 'system:loginlog:query', 2, 'Document', 9, 1, 1, NOW(), 0),
  (63091, 6309, '登录日志删除', '', '', 'system:loginlog:remove', 3, '', 1, 1, 1, NOW(), 0),

  (6310, 6300, '通知公告', '/system/notice', 'system/notice/index', 'system:notice:query', 2, 'Bell', 10, 1, 1, NOW(), 0),
  (63101, 6310, '公告新增', '', '', 'system:notice:add', 3, '', 1, 1, 1, NOW(), 0),
  (63102, 6310, '公告修改', '', '', 'system:notice:edit', 3, '', 2, 1, 1, NOW(), 0),
  (63103, 6310, '公告删除', '', '', 'system:notice:remove', 3, '', 3, 1, 1, NOW(), 0),

  (6311, 6300, '待办事项', '/system/todo', 'system/todo/index', 'system:todo:query', 2, 'Clock', 11, 1, 1, NOW(), 0),
  (63111, 6311, '待办新增', '', '', 'system:todo:add', 3, '', 1, 1, 1, NOW(), 0),
  (63112, 6311, '待办修改', '', '', 'system:todo:edit', 3, '', 2, 1, 1, NOW(), 0),
  (63113, 6311, '待办删除', '', '', 'system:todo:remove', 3, '', 3, 1, 1, NOW(), 0),

  (6312, 6300, 'License 授权', '/system/license', 'system/license/index', 'system:license:query', 2, 'Postcard', 12, 1, 1, NOW(), 0),
  (63121, 6312, '重新加载授权', '', '', 'system:license:reload', 3, '', 1, 1, 1, NOW(), 0);
