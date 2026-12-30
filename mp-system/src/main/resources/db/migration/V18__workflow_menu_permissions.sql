-- V18: 工作流接口使用的 system:workflow:* 权限从未进入 Flyway。
-- 旧根目录 schema_workflow.sql 只含 6 个权限，且缺少 delegate/transfer/save/deploy。
-- 管理员的通配权限掩盖了缺口；普通角色在“角色管理”里根本无法勾选工作流权限。
-- 仅补充权限菜单定义，不默认授予任何普通角色（由管理员按最小权限配置）。
INSERT IGNORE INTO `sys_menu`
  (`menu_id`,`parent_id`,`menu_name`,`path`,`component`,`permission`,`type`,`icon`,`sort`,`visible`,`status`,`create_time`,`deleted`)
VALUES
  (6100, 0, '工作流管理', '/system/workflow', '', 'system:workflow:query', 2, 'FlowChart', 17, 1, 1, NOW(), 0),
  (6101, 6100, '启动流程', '', '', 'system:workflow:start', 3, '', 1, 1, 1, NOW(), 0),
  (6102, 6100, '办理任务', '', '', 'system:workflow:complete', 3, '', 2, 1, 1, NOW(), 0),
  (6103, 6100, '删除流程', '', '', 'system:workflow:delete', 3, '', 3, 1, 1, NOW(), 0),
  (6104, 6100, '挂起流程', '', '', 'system:workflow:suspend', 3, '', 4, 1, 1, NOW(), 0),
  (6105, 6100, '激活流程', '', '', 'system:workflow:activate', 3, '', 5, 1, 1, NOW(), 0),
  (6106, 6100, '保存流程', '', '', 'system:workflow:save', 3, '', 6, 1, 1, NOW(), 0),
  (6107, 6100, '部署流程', '', '', 'system:workflow:deploy', 3, '', 7, 1, 1, NOW(), 0),
  (6108, 6100, '委派任务', '', '', 'system:workflow:delegate', 3, '', 8, 1, 1, NOW(), 0),
  (6109, 6100, '转办任务', '', '', 'system:workflow:transfer', 3, '', 9, 1, 1, NOW(), 0);
