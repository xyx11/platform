-- V14: MFA recovery codes.
CREATE TABLE IF NOT EXISTS `sys_user_mfa_recovery` (
  `id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `code_hash` varchar(100) NOT NULL,
  `used` int NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `used_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_mfa_recovery_user` (`user_id`, `used`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='MFA 恢复码';
