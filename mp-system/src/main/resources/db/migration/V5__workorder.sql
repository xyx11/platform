-- V1 vertical scenario: equipment maintenance work order (报修 -> 派工 -> 维修 -> 验收).
CREATE TABLE IF NOT EXISTS `maint_work_order` (
  `work_order_id` bigint NOT NULL COMMENT '工单 ID',
  `order_no` varchar(32) NOT NULL COMMENT '工单号',
  `title` varchar(120) NOT NULL COMMENT '标题',
  `description` text COMMENT '故障描述',
  `equipment_name` varchar(100) DEFAULT NULL COMMENT '设备名称',
  `location` varchar(100) DEFAULT NULL COMMENT '位置',
  `priority` int DEFAULT 2 COMMENT '1 低 2 普通 3 高 4 紧急',
  `status` int NOT NULL DEFAULT 0 COMMENT '0 待派工 1 已派工 2 维修中 3 待验收 4 已完成 5 已取消',
  `reporter_id` bigint DEFAULT NULL COMMENT '报修人',
  `assignee_id` bigint DEFAULT NULL COMMENT '维修人',
  `report_time` datetime DEFAULT NULL,
  `assign_time` datetime DEFAULT NULL,
  `start_time` datetime DEFAULT NULL,
  `finish_time` datetime DEFAULT NULL,
  `accept_time` datetime DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` int DEFAULT 0,
  PRIMARY KEY (`work_order_id`),
  UNIQUE KEY `uk_work_order_no` (`order_no`),
  KEY `idx_work_order_status` (`status`),
  KEY `idx_work_order_assignee` (`assignee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备维修工单';

-- Menu tree and button permissions.
INSERT IGNORE INTO `sys_menu`
  (`menu_id`,`parent_id`,`menu_name`,`path`,`component`,`permission`,`type`,`icon`,`sort`,`visible`,`status`,`create_time`,`deleted`)
VALUES
  (3000, 0, '维修工单', '/system/workorder', 'system/workorder/index', 'workorder:query', 2, 'Tools', 5, 1, 1, NOW(), 0),
  (3001, 3000, '报修', '', '', 'workorder:add', 3, '', 1, 1, 1, NOW(), 0),
  (3002, 3000, '派工', '', '', 'workorder:assign', 3, '', 2, 1, 1, NOW(), 0),
  (3003, 3000, '开始维修', '', '', 'workorder:start', 3, '', 3, 1, 1, NOW(), 0),
  (3004, 3000, '提交验收', '', '', 'workorder:submit', 3, '', 4, 1, 1, NOW(), 0),
  (3005, 3000, '验收完成', '', '', 'workorder:accept', 3, '', 5, 1, 1, NOW(), 0),
  (3006, 3000, '取消工单', '', '', 'workorder:cancel', 3, '', 6, 1, 1, NOW(), 0);

INSERT IGNORE INTO `sys_role`
  (`role_id`,`role_name`,`role_code`,`description`,`status`,`sort`,`create_time`,`deleted`)
VALUES
  (10, '维修主管', 'maintenance_manager', '可报修、派工、验收', 1, 10, NOW(), 0),
  (11, '维修工程师', 'technician', '可查看、开始维修、提交验收', 1, 11, NOW(), 0);

INSERT IGNORE INTO `sys_role_menu` (`role_id`,`menu_id`) VALUES
  (10,3000),(10,3001),(10,3002),(10,3003),(10,3004),(10,3005),(10,3006),
  (11,3000),(11,3003),(11,3004);
