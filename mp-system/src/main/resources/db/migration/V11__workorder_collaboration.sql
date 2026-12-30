CREATE TABLE IF NOT EXISTS `maint_work_order_event` (
  `event_id` bigint NOT NULL,
  `work_order_id` bigint NOT NULL,
  `event_type` varchar(32) NOT NULL,
  `from_status` int DEFAULT NULL,
  `to_status` int DEFAULT NULL,
  `operator_id` bigint DEFAULT NULL,
  `operator_name` varchar(50) DEFAULT NULL,
  `content` varchar(500) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`event_id`),
  KEY `idx_wo_event` (`work_order_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='维修工单事件';

CREATE TABLE IF NOT EXISTS `maint_work_order_comment` (
  `comment_id` bigint NOT NULL,
  `work_order_id` bigint NOT NULL,
  `user_id` bigint DEFAULT NULL,
  `user_name` varchar(50) DEFAULT NULL,
  `content` varchar(1000) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `deleted` int DEFAULT 0,
  PRIMARY KEY (`comment_id`),
  KEY `idx_wo_comment` (`work_order_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='维修工单评论';

CREATE TABLE IF NOT EXISTS `maint_work_order_attachment` (
  `attachment_id` bigint NOT NULL,
  `work_order_id` bigint NOT NULL,
  `file_id` bigint NOT NULL,
  `original_name` varchar(255) DEFAULT NULL,
  `file_name` varchar(255) DEFAULT NULL,
  `file_size` bigint DEFAULT NULL,
  `file_type` varchar(100) DEFAULT NULL,
  `upload_user_id` bigint DEFAULT NULL,
  `upload_user_name` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `deleted` int DEFAULT 0,
  PRIMARY KEY (`attachment_id`),
  KEY `idx_wo_attachment` (`work_order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='维修工单附件';

INSERT IGNORE INTO `sys_menu`
  (`menu_id`,`parent_id`,`menu_name`,`path`,`component`,`permission`,`type`,`icon`,`sort`,`visible`,`status`,`create_time`,`deleted`)
VALUES
  (3007, 3000, '评论', '', '', 'workorder:comment', 3, '', 7, 1, 1, NOW(), 0),
  (3008, 3000, '附件', '', '', 'workorder:attach', 3, '', 8, 1, 1, NOW(), 0);

INSERT IGNORE INTO `sys_role_menu` (`role_id`,`menu_id`) VALUES
  (10,3007),(10,3008),(11,3007),(11,3008);
