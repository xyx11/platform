# 数据权限规则实体设计文档

## SysDataPermissionRule 实体说明

该实体用于定义细粒度的数据权限控制规则，支持行级、列级和字段级权限控制。

### 字段说明

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | Long | 规则 ID |
| roleId | Long | 角色 ID |
| menuId | Long | 菜单 ID |
| tableName | String | 表名 |
| permissionType | Integer | 权限类型<br>1-行级权限<br>2-列级权限<br>3-字段级权限 |
| ruleExpression | String | 规则表达式（SpEL） |
| allowedColumns | String | 允许访问的字段（列级权限使用） |
| deniedColumns | String | 禁止访问的字段（列级权限使用） |
| dataFilter | String | 数据过滤条件（行级权限使用） |
| status | Integer | 状态 (0:停用 1:启用) |
| remark | String | 备注 |
| createBy | Long | 创建者 ID |
| createTime | LocalDateTime | 创建时间 |
| updateBy | Long | 更新者 ID |
| updateTime | LocalDateTime | 更新时间 |
| deleted | Integer | 删除标志 (0:正常 1:删除) |

### 权限类型说明

#### 行级权限（permissionType = 1）
- 控制用户可以访问哪些数据行
- 通过 `dataFilter` 字段定义过滤条件
- 示例：`dept_id = #user.deptId`

#### 列级权限（permissionType = 2）
- 控制用户可以访问哪些列
- 通过 `allowedColumns` 和 `deniedColumns` 字段定义
- 示例：允许访问 `name`, `email` 字段，禁止访问 `password` 字段

#### 字段级权限（permissionType = 3）
- 控制用户可以修改或查看哪些字段
- 支持更精细的权限控制
- 可以通过 SpEL 表达式进行动态控制

### 使用示例

#### 行级权限规则
```sql
INSERT INTO sys_data_permission_rule (
    role_id, menu_id, table_name, permission_type,
    data_filter, status
) VALUES (
    1, 1001, 'sys_user', 1,
    'dept_id in #user.deptIds', 1
);
```

#### 列级权限规则
```sql
INSERT INTO sys_data_permission_rule (
    role_id, menu_id, table_name, permission_type,
    allowed_columns, denied_columns, status
) VALUES (
    1, 1002, 'sys_user', 2,
    'name,email,phone', 'password,salt', 1
);
```

### 数据库设计

#### 表结构
```sql
CREATE TABLE `sys_data_permission_rule` (
  `id` bigint NOT NULL COMMENT '规则 ID',
  `role_id` bigint DEFAULT NULL COMMENT '角色 ID',
  `menu_id` bigint DEFAULT NULL COMMENT '菜单 ID',
  `table_name` varchar(100) DEFAULT NULL COMMENT '表名',
  `permission_type` int DEFAULT NULL COMMENT '权限类型 (1-行级, 2-列级, 3-字段级)',
  `rule_expression` text COMMENT '规则表达式（SpEL）',
  `allowed_columns` varchar(500) DEFAULT NULL COMMENT '允许访问的字段',
  `denied_columns` varchar(500) DEFAULT NULL COMMENT '禁止访问的字段',
  `data_filter` text COMMENT '数据过滤条件',
  `status` int DEFAULT '1' COMMENT '状态 (0:停用 1:启用)',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`id`),
  KEY `idx_role_menu` (`role_id`,`menu_id`),
  KEY `idx_table_name` (`table_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 系统集成

该实体与以下模块紧密相关：
- **权限管理模块**：用于配置和管理权限规则
- **数据访问层**：通过拦截器应用权限规则
- **用户认证模块**：获取当前用户信息以进行权限校验