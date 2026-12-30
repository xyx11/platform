-- V13: TOTP MFA secret per user.
CREATE TABLE IF NOT EXISTS `sys_user_mfa` (
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `secret` varchar(255) NOT NULL COMMENT 'AES-GCM 加密后的 TOTP secret',
  `enabled` int NOT NULL DEFAULT 0 COMMENT '是否启用 (0 待确认 1 已启用)',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户 MFA 配置';
