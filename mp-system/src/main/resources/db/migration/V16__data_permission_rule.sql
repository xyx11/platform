-- 数据权限规则表：DataPermissionController / SysDataPermissionRuleMapper 依赖此表。
CREATE TABLE IF NOT EXISTS `sys_data_permission_rule` (
  `id` bigint NOT NULL COMMENT '规则 ID',
  `role_id` bigint DEFAULT NULL COMMENT '角色 ID',
  `menu_id` bigint DEFAULT NULL COMMENT '菜单 ID',
  `table_name` varchar(100) DEFAULT NULL COMMENT '目标表名',
  `permission_type` int DEFAULT 1 COMMENT '权限类型：1 行级 2 列级 3 字段级',
  `rule_expression` text COMMENT '规则表达式（SpEL）',
  `allowed_columns` varchar(500) DEFAULT NULL COMMENT '允许访问的列',
  `denied_columns` varchar(500) DEFAULT NULL COMMENT '禁止访问的列',
  `data_filter` text COMMENT '数据过滤条件',
  `status` int DEFAULT 1 COMMENT '状态：0 停用 1 启用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` int DEFAULT 0 COMMENT '逻辑删除：0 正常 1 删除',
  PRIMARY KEY (`id`),
  KEY `idx_dpr_role_menu` (`role_id`, `menu_id`),
  KEY `idx_dpr_table` (`table_name`),
  KEY `idx_dpr_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据权限规则';
