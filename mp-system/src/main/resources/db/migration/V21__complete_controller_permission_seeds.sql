-- V21: V20 只覆盖 12 个标准管理页面的权限，但控制器仍引用 20 个未定义的权限字符串。
-- 没有 sys_menu 权限节点时，管理员无法通过角色菜单树把审计日志、文件管理、表单数据、
-- 消息中心、通知发送、WebSocket 推送和首页统计等权限授予非管理员角色；由于 admin
-- 始终通过 StpInterfaceImpl 返回 "*"，空库和仅用 admin 的冒烟很容易掩盖这一配置缺口。
-- 这里只补权限节点，不默认授予任何角色，也不改变对应接口现有权限判断。
-- 全部为 type=3 权限叶子，直接挂在“系统管理”目录下，避免制造没有前端页面的假菜单。
INSERT IGNORE INTO `sys_menu`
  (`menu_id`,`parent_id`,`menu_name`,`path`,`component`,`permission`,`type`,`icon`,`sort`,`visible`,`status`,`create_time`,`deleted`)
VALUES
  (63130, 6300, '审计日志查询', '', '', 'system:audit-log:list', 3, '', 30, 1, 1, NOW(), 0),
  (63131, 6300, '审计日志详情', '', '', 'system:audit-log:query', 3, '', 31, 1, 1, NOW(), 0),
  (63132, 6300, '审计日志删除', '', '', 'system:audit-log:remove', 3, '', 32, 1, 1, NOW(), 0),
  (63133, 6300, '审计日志清空', '', '', 'system:audit-log:clear', 3, '', 33, 1, 1, NOW(), 0),

  (63134, 6300, '文件查询', '', '', 'system:file:query', 3, '', 34, 1, 1, NOW(), 0),
  (63135, 6300, '文件上传', '', '', 'system:file:upload', 3, '', 35, 1, 1, NOW(), 0),
  (63136, 6300, '文件删除', '', '', 'system:file:remove', 3, '', 36, 1, 1, NOW(), 0),

  (63137, 6300, '表单数据列表', '', '', 'system:form-data:list', 3, '', 37, 1, 1, NOW(), 0),
  (63138, 6300, '表单数据详情', '', '', 'system:form-data:query', 3, '', 38, 1, 1, NOW(), 0),
  (63139, 6300, '表单数据审核', '', '', 'system:form-data:audit', 3, '', 39, 1, 1, NOW(), 0),
  (63140, 6300, '表单数据删除', '', '', 'system:form-data:remove', 3, '', 40, 1, 1, NOW(), 0),

  (63141, 6300, '首页统计查询', '', '', 'system:index:query', 3, '', 41, 1, 1, NOW(), 0),
  (63142, 6300, '消息列表', '', '', 'system:message:list', 3, '', 42, 1, 1, NOW(), 0),
  (63143, 6300, '消息详情', '', '', 'system:message:query', 3, '', 43, 1, 1, NOW(), 0),
  (63144, 6300, '消息发送', '', '', 'system:message:add', 3, '', 44, 1, 1, NOW(), 0),
  (63145, 6300, '消息撤回', '', '', 'system:message:withdraw', 3, '', 45, 1, 1, NOW(), 0),
  (63146, 6300, '消息清理', '', '', 'system:message:remove', 3, '', 46, 1, 1, NOW(), 0),

  (63147, 6300, '发送通知', '', '', 'system:notification:send', 3, '', 47, 1, 1, NOW(), 0),
  (63148, 6300, 'WebSocket 指定用户发送', '', '', 'system:ws:send', 3, '', 48, 1, 1, NOW(), 0),
  (63149, 6300, 'WebSocket 广播', '', '', 'system:ws:broadcast', 3, '', 49, 1, 1, NOW(), 0);
