-- V15: password update time and password history.
ALTER TABLE `sys_user`
  ADD COLUMN `password_update_time` datetime DEFAULT NULL COMMENT '密码最后修改时间';

UPDATE `sys_user`
SET `password_update_time` = COALESCE(`create_time`, NOW())
WHERE `password_update_time` IS NULL;

CREATE TABLE IF NOT EXISTS `sys_password_history` (
  `id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `password_hash` varchar(100) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_password_history_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='密码历史';
