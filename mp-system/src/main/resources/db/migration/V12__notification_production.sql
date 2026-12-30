-- V12: message lifecycle, notification templates and email outbox.
-- 站内消息增加过期时间；通知内容模板化；邮件通知落出箱后异步重试。

ALTER TABLE `sys_message`
  ADD COLUMN `expire_time` datetime DEFAULT NULL COMMENT '过期时间，NULL 表示不过期',
  ADD KEY `idx_message_expire` (`expire_time`);

CREATE TABLE IF NOT EXISTS `sys_notification_template` (
  `template_id` bigint NOT NULL COMMENT '模板 ID',
  `template_code` varchar(64) NOT NULL COMMENT '模板编码，如 WORKORDER_ASSIGN',
  `template_name` varchar(128) NOT NULL COMMENT '模板名称',
  `title_template` varchar(255) NOT NULL COMMENT '标题模板，支持 ${var}',
  `content_template` text NOT NULL COMMENT '内容模板，支持 ${var}',
  `channels` varchar(64) NOT NULL DEFAULT 'INAPP' COMMENT '发送渠道，逗号分隔：INAPP,EMAIL',
  `enabled` int NOT NULL DEFAULT 1 COMMENT '是否启用 (0:否 1:是)',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` int NOT NULL DEFAULT 0 COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`template_id`),
  UNIQUE KEY `uk_notification_template_code` (`template_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知模板';

CREATE TABLE IF NOT EXISTS `sys_notification_outbox` (
  `id` bigint NOT NULL COMMENT '出箱 ID',
  `channel` varchar(16) NOT NULL DEFAULT 'EMAIL' COMMENT '渠道：EMAIL',
  `template_code` varchar(64) DEFAULT NULL COMMENT '模板编码',
  `recipient` varchar(255) NOT NULL COMMENT '收件人',
  `subject` varchar(255) DEFAULT NULL COMMENT '主题',
  `content` text COMMENT '内容',
  `status` varchar(16) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/SENDING/SENT/FAILED',
  `retry_count` int NOT NULL DEFAULT 0 COMMENT '已重试次数',
  `max_retry` int NOT NULL DEFAULT 3 COMMENT '最大重试次数',
  `next_retry_time` datetime DEFAULT NULL COMMENT '下次重试时间',
  `last_error` varchar(500) DEFAULT NULL COMMENT '最后一次错误',
  `biz_type` varchar(32) DEFAULT NULL COMMENT '业务类型',
  `biz_id` varchar(64) DEFAULT NULL COMMENT '业务 ID',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_outbox_dispatch` (`status`, `next_retry_time`),
  KEY `idx_outbox_biz` (`biz_type`, `biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知出箱（邮件重试）';

INSERT IGNORE INTO `sys_notification_template`
  (`template_id`, `template_code`, `template_name`, `title_template`, `content_template`,
   `channels`, `enabled`, `remark`, `create_time`, `update_time`, `deleted`)
VALUES
  (1, 'WORKORDER_ASSIGN', '工单派工通知',
   '新维修工单：${orderTitle}',
   '工单 ${orderNo}（${equipmentName}）已派给你，请及时处理。',
   'INAPP,EMAIL', 1, '内置模板', NOW(), NOW(), 0),
  (2, 'WORKORDER_SUBMIT', '工单提交验收通知',
   '工单待验收：${orderTitle}',
   '工单 ${orderNo}（${equipmentName}）已提交验收，请及时处理。',
   'INAPP,EMAIL', 1, '内置模板', NOW(), NOW(), 0),
  (3, 'WORKORDER_ACCEPT', '工单验收通知',
   '工单已验收：${orderTitle}',
   '工单 ${orderNo}（${equipmentName}）已验收完成。',
   'INAPP,EMAIL', 1, '内置模板', NOW(), NOW(), 0);

INSERT IGNORE INTO `sys_menu`
  (`menu_id`,`parent_id`,`menu_name`,`path`,`component`,`permission`,`type`,`icon`,`sort`,`visible`,`status`,`create_time`,`deleted`)
VALUES
  (3100, 0, '通知模板', '/system/notification-template', 'system/notification-template/index',
   'system:notification:template:list', 2, 'Message', 6, 1, 1, NOW(), 0),
  (3101, 3100, '新增模板', '', '', 'system:notification:template:add', 3, '', 1, 1, 1, NOW(), 0),
  (3102, 3100, '编辑模板', '', '', 'system:notification:template:edit', 3, '', 2, 1, 1, NOW(), 0),
  (3103, 3100, '删除模板', '', '', 'system:notification:template:remove', 3, '', 3, 1, 1, NOW(), 0),
  (3200, 0, '邮件队列', '/system/notification-outbox', 'system/notification-outbox/index',
   'system:notification:outbox:list', 2, 'Promotion', 7, 1, 1, NOW(), 0),
  (3201, 3200, '重试邮件', '', '', 'system:notification:outbox:retry', 3, '', 1, 1, 1, NOW(), 0);
