-- V1 baseline: business tables (Flowable ACT_*/FLW_* managed by Flowable).
-- Generated from the current micro_platform schema; keep DDL-only.


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `form_data` (
  `id` bigint NOT NULL COMMENT '数据 ID',
  `form_id` bigint NOT NULL COMMENT '表单 ID',
  `form_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '表单编码',
  `form_data` text COLLATE utf8mb4_unicode_ci COMMENT '表单数据 JSON',
  `submitter_id` bigint DEFAULT NULL COMMENT '提交者 ID',
  `submitter_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '提交者名称',
  `submit_time` datetime DEFAULT NULL COMMENT '提交时间',
  `status` int DEFAULT '0' COMMENT '状态 (0:草稿 1:已提交 2:已审核 3:已驳回)',
  `process_instance_id` bigint DEFAULT NULL COMMENT '流程实例 ID',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  `tenant_id` bigint DEFAULT NULL COMMENT '租户 ID',
  PRIMARY KEY (`id`),
  KEY `idx_form_id` (`form_id`),
  KEY `idx_submitter_id` (`submitter_id`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='表单数据表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `form_definition` (
  `id` bigint NOT NULL,
  `form_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '表单名称',
  `form_code` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '表单编码',
  `form_type` int DEFAULT NULL COMMENT '表单类型',
  `content` text COLLATE utf8mb4_general_ci COMMENT '表单内容',
  `form_config` text COLLATE utf8mb4_general_ci COMMENT '表单配置',
  `external_url` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '外部链接',
  `form_schema` text COLLATE utf8mb4_general_ci COMMENT '表单 Schema',
  `data_source_config` text COLLATE utf8mb4_general_ci COMMENT '数据源配置',
  `status` int DEFAULT NULL COMMENT '状态',
  `version` int DEFAULT NULL COMMENT '版本号',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_by_name` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '创建者名称',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_by_name` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '更新者名称',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` tinyint DEFAULT '0' COMMENT '逻辑删除标志',
  `deleted` int DEFAULT '0' COMMENT '删除标志',
  `tenant_id` bigint DEFAULT NULL COMMENT '租户 ID',
  PRIMARY KEY (`id`),
  KEY `idx_form_code` (`form_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_command_log` (
  `command_id` bigint NOT NULL COMMENT '命令 ID',
  `command_type` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '命令类型',
  `command_content` text COLLATE utf8mb4_unicode_ci COMMENT '命令内容',
  `command_result` text COLLATE utf8mb4_unicode_ci COMMENT '命令结果',
  `execute_time` bigint DEFAULT NULL COMMENT '执行时长（毫秒）',
  `execute_by` bigint DEFAULT NULL COMMENT '执行者 ID',
  `execute_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '执行者名称',
  `execute_time_str` datetime DEFAULT NULL COMMENT '执行时间',
  `status` int DEFAULT '0' COMMENT '状态：0-失败 1-成功',
  `error_msg` text COLLATE utf8mb4_unicode_ci COMMENT '错误消息',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`command_id`),
  KEY `idx_execute_by` (`execute_by`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='命令执行记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_config` (
  `config_id` bigint NOT NULL COMMENT '参数主键',
  `config_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '参数名称',
  `config_key` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '参数键名',
  `config_value` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '参数键值',
  `config_type` int DEFAULT NULL COMMENT '系统内置 (0:是 1:否)',
  `status` int DEFAULT NULL COMMENT '状态 (0:禁用 1:正常)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`config_id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='参数配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_data_permission` (
  `id` bigint NOT NULL COMMENT '权限 ID',
  `role_id` bigint NOT NULL COMMENT '角色 ID',
  `menu_id` bigint DEFAULT NULL COMMENT '菜单 ID',
  `table_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '表名',
  `permission_type` int DEFAULT NULL COMMENT '权限类型 (1:行级 2:列级 3:字段级)',
  `rule_expression` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '规则表达式（SpEL）',
  `allowed_columns` text COLLATE utf8mb4_unicode_ci COMMENT '允许的字段',
  `denied_columns` text COLLATE utf8mb4_unicode_ci COMMENT '禁止的字段',
  `data_filter` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '数据过滤条件',
  `status` int DEFAULT '1' COMMENT '状态 (0:停用 1:启用)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_table_name` (`table_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据权限规则表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dept` (
  `dept_id` bigint NOT NULL COMMENT '部门 ID',
  `parent_id` bigint DEFAULT NULL COMMENT '父部门 ID',
  `dept_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '部门名称',
  `sort` int DEFAULT NULL COMMENT '排序',
  `leader` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '负责人',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '联系电话',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `status` int DEFAULT NULL COMMENT '状态 (0:禁用 1:正常)',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统部门表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_data` (
  `dict_code` bigint NOT NULL COMMENT '字典主键',
  `dict_type` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '字典类型',
  `dict_label` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '字典标签',
  `dict_value` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '字典值',
  `sort` int DEFAULT NULL COMMENT '排序',
  `status` int DEFAULT NULL COMMENT '状态 (0:禁用 1:正常)',
  `css_class` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '样式属性',
  `list_class` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '表格回显样式',
  `is_default` int DEFAULT NULL COMMENT '是否默认 (0:是 1:否)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`dict_code`),
  KEY `idx_dict_type` (`dict_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='字典数据表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_type` (
  `dict_id` bigint NOT NULL COMMENT '字典主键',
  `dict_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '字典名称',
  `dict_type` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '字典类型',
  `status` int DEFAULT NULL COMMENT '状态 (0:禁用 1:正常)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`dict_id`),
  UNIQUE KEY `uk_dict_type` (`dict_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='字典类型表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_file` (
  `file_id` bigint NOT NULL COMMENT '文件 ID',
  `file_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文件名',
  `original_name` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '原始文件名',
  `file_ext` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文件扩展名',
  `file_path` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文件路径',
  `file_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文件 URL',
  `create_by` bigint DEFAULT NULL COMMENT '上传用户 ID',
  `create_by_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '上传用户名',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `file_type` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文件类型 (MIME)',
  `file_size` bigint DEFAULT NULL COMMENT '文件大小 (字节)',
  `upload_user` bigint DEFAULT NULL COMMENT '上传用户 ID',
  `upload_time` datetime DEFAULT NULL COMMENT '上传时间',
  `status` int DEFAULT '1' COMMENT '状态 (0:禁用 1:正常)',
  `deleted` int DEFAULT '0' COMMENT '逻辑删除标记',
  PRIMARY KEY (`file_id`),
  KEY `idx_upload_user` (`upload_user`),
  KEY `idx_upload_time` (`upload_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文件管理表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_job` (
  `job_id` bigint NOT NULL COMMENT '任务 ID',
  `job_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '任务名称',
  `job_group` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '任务组名',
  `invoke_target` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '调用目标字符串',
  `cron_expression` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'Cron 执行表达式',
  `misfire_policy` int DEFAULT '3' COMMENT '执行策略 (1:立即执行 2:取消执行 3:跳过执行)',
  `concurrent` int DEFAULT '1' COMMENT '是否并发执行 (0:允许 1:禁止)',
  `status` int DEFAULT NULL COMMENT '状态 (0:暂停 1:正常)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`job_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='定时任务表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_job_log` (
  `job_log_id` bigint NOT NULL COMMENT '日志 ID',
  `job_id` bigint DEFAULT NULL COMMENT '任务 ID',
  `job_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '任务名称',
  `job_group` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '任务组名',
  `invoke_target` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '调用目标字符串',
  `job_message` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '日志信息',
  `status` int DEFAULT NULL COMMENT '执行状态 (0:正常 1:失败)',
  `exception_info` text COLLATE utf8mb4_unicode_ci COMMENT '异常信息',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`job_log_id`),
  KEY `idx_job_id` (`job_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='定时任务日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_login_log` (
  `log_id` bigint NOT NULL COMMENT '访问 ID',
  `user_id` bigint DEFAULT NULL COMMENT '用户 ID',
  `username` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户账号',
  `status` int DEFAULT NULL COMMENT '登录状态 (0:失败 1:成功)',
  `ip` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '登录 IP 地址',
  `location` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '登录地点',
  `browser` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '浏览器类型',
  `os` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '操作系统',
  `msg` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '提示消息',
  `login_time` datetime DEFAULT NULL COMMENT '登录时间',
  PRIMARY KEY (`log_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_login_time` (`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='登录日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_menu` (
  `menu_id` bigint NOT NULL COMMENT '菜单 ID',
  `parent_id` bigint DEFAULT NULL COMMENT '父菜单 ID',
  `menu_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单名称',
  `path` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '路由地址',
  `component` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '组件路径',
  `permission` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '权限标识',
  `type` int DEFAULT NULL COMMENT '菜单类型 (1:目录 2:菜单 3:按钮)',
  `icon` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图标',
  `sort` int DEFAULT NULL COMMENT '排序',
  `is_frame` int DEFAULT NULL COMMENT '是否外链 (0:是 1:否)',
  `is_cache` int DEFAULT NULL COMMENT '是否缓存 (0:缓存 1:不缓存)',
  `visible` int DEFAULT NULL COMMENT '是否显示 (0:隐藏 1:显示)',
  `status` int DEFAULT NULL COMMENT '状态 (0:禁用 1:正常)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统菜单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_message` (
  `id` bigint NOT NULL COMMENT '消息 ID',
  `message_type` int DEFAULT NULL COMMENT '消息类型 (1:系统消息 2:通知消息 3:待办消息 4:预警消息)',
  `title` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '消息标题',
  `content` text COLLATE utf8mb4_unicode_ci COMMENT '消息内容',
  `level` int DEFAULT NULL COMMENT '消息级别 (1:普通 2:重要 3:紧急)',
  `sender_id` bigint DEFAULT NULL COMMENT '发送者 ID',
  `sender_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '发送者名称',
  `receiver_id` bigint DEFAULT NULL COMMENT '接收者 ID (0 表示所有人)',
  `receiver_dept_id` bigint DEFAULT NULL COMMENT '接收者部门 ID',
  `receiver_role_id` bigint DEFAULT NULL COMMENT '接收者角色 ID',
  `is_read` int DEFAULT '0' COMMENT '是否已读 (0:未读 1:已读)',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `schedule_time` datetime DEFAULT NULL COMMENT '定时发送时间',
  `send_status` int DEFAULT '0' COMMENT '发送状态 (0:草稿 1:已发送 2:已撤回)',
  `send_time` datetime DEFAULT NULL COMMENT '发送时间',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  `tenant_id` bigint DEFAULT NULL COMMENT '租户 ID',
  PRIMARY KEY (`id`),
  KEY `idx_sender_id` (`sender_id`),
  KEY `idx_receiver_id` (`receiver_id`),
  KEY `idx_send_status` (`send_status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_message_receiver` (
  `id` bigint NOT NULL COMMENT '主键 ID',
  `message_id` bigint NOT NULL COMMENT '消息 ID',
  `receiver_id` bigint NOT NULL COMMENT '接收者 ID',
  `receiver_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '接收者名称',
  `dept_id` bigint DEFAULT NULL COMMENT '部门 ID',
  `is_read` int DEFAULT '0' COMMENT '读取状态 (0:未读 1:已读)',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_message_id` (`message_id`),
  KEY `idx_receiver_id` (`receiver_id`),
  KEY `idx_is_read` (`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息接收者表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_notice` (
  `notice_id` bigint NOT NULL COMMENT '公告 ID',
  `notice_title` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '公告标题',
  `notice_type` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '公告类型 (1:通知 2:公告)',
  `notice_content` text COLLATE utf8mb4_unicode_ci COMMENT '公告内容',
  `status` int DEFAULT '1' COMMENT '状态 (0:关闭 1:正常)',
  `publish_time` datetime DEFAULT NULL COMMENT '发布时间',
  `timing_publish` int DEFAULT '0' COMMENT '是否定时发布 (0:否 1:是)',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_by_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者名称',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `deleted` int DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`notice_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知公告表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_notice_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `notice_id` bigint NOT NULL COMMENT '公告 ID',
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `read_status` tinyint DEFAULT '0' COMMENT '阅读状态：0=未读，1=已读',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_notice_user` (`notice_id`,`user_id`),
  KEY `idx_user_read` (`user_id`,`read_status`)
) ENGINE=InnoDB AUTO_INCREMENT=2032478520996847619 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知公告阅读记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_operation_log` (
  `id` bigint NOT NULL COMMENT '访问 ID',
  `title` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '模块标题',
  `business_type` int DEFAULT '0' COMMENT '业务类型',
  `method` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '方法名称',
  `request_method` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '请求方式',
  `operator_type` int DEFAULT '0' COMMENT '操作类别',
  `oper_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '操作人员',
  `dept_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '部门名称',
  `oper_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '请求 URL',
  `oper_ip` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '主机地址',
  `oper_location` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '操作地点',
  `oper_param` text COLLATE utf8mb4_unicode_ci,
  `json_result` text COLLATE utf8mb4_unicode_ci,
  `status` int DEFAULT '0' COMMENT '操作状态 (0:正常 1:异常)',
  `error_msg` varchar(2000) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '错误消息',
  `oper_time` datetime DEFAULT NULL COMMENT '操作时间',
  `cost_time` int DEFAULT '0' COMMENT '消耗时间',
  PRIMARY KEY (`id`),
  KEY `idx_oper_time` (`oper_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_post` (
  `post_id` bigint NOT NULL COMMENT '岗位 ID',
  `post_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '岗位编码',
  `post_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '岗位名称',
  `post_sort` int DEFAULT NULL COMMENT '岗位排序',
  `status` int DEFAULT NULL COMMENT '状态 (0:禁用 1:正常)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_by_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者名称',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`post_id`),
  UNIQUE KEY `uk_post_code` (`post_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统岗位表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `role_id` bigint NOT NULL COMMENT '角色 ID',
  `role_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '角色名称',
  `role_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '角色编码',
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '角色描述',
  `data_scope` int DEFAULT NULL COMMENT '数据权限范围',
  `status` int DEFAULT NULL COMMENT '状态 (0:禁用 1:正常)',
  `sort` int DEFAULT NULL COMMENT '排序',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`role_id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_menu` (
  `role_id` bigint NOT NULL COMMENT '角色 ID',
  `menu_id` bigint NOT NULL COMMENT '菜单 ID',
  PRIMARY KEY (`role_id`,`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_task_attachment` (
  `attachment_id` bigint NOT NULL COMMENT '附件 ID',
  `todo_id` bigint NOT NULL COMMENT '待办 ID',
  `attachment_name` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '附件名称',
  `attachment_path` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '附件路径',
  `attachment_type` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '附件类型',
  `file_size` bigint DEFAULT NULL COMMENT '文件大小 (字节)',
  `upload_user_id` bigint DEFAULT NULL COMMENT '上传人 ID',
  `upload_user_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '上传人名称',
  `download_count` int DEFAULT '0' COMMENT '下载次数',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`attachment_id`),
  KEY `idx_todo_id` (`todo_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='待办事项附件表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_task_comment` (
  `comment_id` bigint NOT NULL COMMENT '评论 ID',
  `todo_id` bigint NOT NULL COMMENT '待办 ID',
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `content` text COLLATE utf8mb4_unicode_ci COMMENT '评论内容',
  `parent_id` bigint DEFAULT NULL COMMENT '父评论 ID',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_by_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者名称',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`comment_id`),
  KEY `idx_todo_id` (`todo_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='待办事项评论表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_tenant` (
  `id` bigint NOT NULL COMMENT '租户 ID',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '租户名称',
  `code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '租户编码',
  `contact` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '联系人',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '联系电话',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `status` int DEFAULT '1' COMMENT '租户状态 (0:禁用 1:正常)',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_tenant_package` (
  `id` bigint NOT NULL COMMENT '套餐 ID',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '套餐名称',
  `code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '套餐编码',
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '套餐描述',
  `package_type` int DEFAULT NULL COMMENT '套餐类型 (1:免费版 2:基础版 3:专业版 4:企业版 5:定制版)',
  `price` decimal(10,2) DEFAULT NULL COMMENT '价格（元/月）',
  `max_users` int DEFAULT NULL COMMENT '最大用户数',
  `max_depts` int DEFAULT NULL COMMENT '最大部门数',
  `max_storage` int DEFAULT NULL COMMENT '最大存储空间（MB）',
  `features` text COLLATE utf8mb4_unicode_ci COMMENT '可用功能模块（JSON）',
  `status` int DEFAULT '1' COMMENT '状态 (0:停用 1:启用)',
  `sort` int DEFAULT '0' COMMENT '排序',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户套餐表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_todo` (
  `todo_id` bigint NOT NULL COMMENT '待办 ID',
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `todo_title` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '待办标题',
  `todo_content` text COLLATE utf8mb4_unicode_ci COMMENT '待办内容',
  `todo_type` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '待办类型 (1=工作 2=会议 3=提醒 4=其他)',
  `priority` int DEFAULT '3' COMMENT '优先级 (1=紧急重要 2=重要 3=一般 4=次要)',
  `status` int DEFAULT '0' COMMENT '状态 (0=待处理 1=已完成 2=已取消)',
  `plan_time` datetime DEFAULT NULL COMMENT '计划完成时间',
  `actual_time` datetime DEFAULT NULL COMMENT '实际完成时间',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_by_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建者名称',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`todo_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_todo_type` (`todo_type`),
  KEY `idx_priority` (`priority`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='待办事项表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_todo_recycle_bin` (
  `recycle_id` bigint NOT NULL COMMENT '回收站 ID',
  `todo_id` bigint NOT NULL COMMENT '待办 ID',
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `todo_title` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '待办标题',
  `todo_content` text COLLATE utf8mb4_unicode_ci COMMENT '待办内容',
  `delete_by` bigint DEFAULT NULL COMMENT '删除人 ID',
  `delete_by_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '删除人名称',
  `delete_time` datetime DEFAULT NULL COMMENT '删除时间',
  `recover_time` datetime DEFAULT NULL COMMENT '恢复时间',
  `is_recover` int DEFAULT '0' COMMENT '是否已恢复 (0=未恢复 1=已恢复)',
  PRIMARY KEY (`recycle_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_todo_id` (`todo_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='待办事项回收站表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_todo_tag` (
  `tag_id` bigint NOT NULL COMMENT '标签 ID',
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `tag_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '标签名称',
  `tag_color` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '标签颜色',
  `sort` int DEFAULT '0' COMMENT '排序',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志',
  PRIMARY KEY (`tag_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='待办事项标签表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_todo_tag_relation` (
  `relation_id` bigint NOT NULL COMMENT '关联 ID',
  `todo_id` bigint NOT NULL COMMENT '待办 ID',
  `tag_id` bigint NOT NULL COMMENT '标签 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`relation_id`),
  KEY `idx_todo_id` (`todo_id`),
  KEY `idx_tag_id` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='待办事项与标签关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门 ID',
  `username` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户名',
  `password` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '密码',
  `nickname` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '昵称',
  `avatar` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '头像',
  `gender` int DEFAULT NULL COMMENT '性别 (0:女 1:男)',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机号',
  `status` int DEFAULT NULL COMMENT '状态 (0:禁用 1:正常)',
  `login_ip` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最后登录 IP',
  `login_date` datetime DEFAULT NULL COMMENT '最后登录时间',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `role_id` bigint NOT NULL COMMENT '角色 ID',
  PRIMARY KEY (`user_id`,`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `wf_form_binding` (
  `id` bigint NOT NULL COMMENT '绑定 ID',
  `process_definition_key` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '流程定义 Key',
  `process_definition_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '流程定义 ID',
  `task_definition_key` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '任务节点 Key',
  `form_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '表单编码',
  `form_name` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '表单名称',
  `form_type` int DEFAULT NULL COMMENT '表单类型 (1:启动表单 2:办理表单)',
  `binding_key` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '绑定关系唯一标识',
  `status` int DEFAULT '1' COMMENT '状态 (0:停用 1:启用)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建者 ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者 ID',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `deleted` int DEFAULT '0' COMMENT '删除标志 (0:正常 1:删除)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_binding_key` (`binding_key`),
  KEY `idx_process_key` (`process_definition_key`),
  KEY `idx_task_key` (`task_definition_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工作流表单绑定关系表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `workflow_form_binding` (
  `binding_id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  `process_definition_key` varchar(64) COLLATE utf8mb4_general_ci NOT NULL COMMENT '流程定义 Key',
  `process_definition_name` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '流程定义名称',
  `task_definition_key` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '任务定义 Key（启动表单为空）',
  `task_name` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '任务名称',
  `form_key` varchar(64) COLLATE utf8mb4_general_ci NOT NULL COMMENT '表单 Key',
  `form_name` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '表单名称',
  `form_type` tinyint NOT NULL DEFAULT '1' COMMENT '表单类型：1-启动表单，2-办理表单',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-停用，1-启用',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `form_schema` text COLLATE utf8mb4_general_ci COMMENT '表单 Schema（JSON）',
  `form_config` text COLLATE utf8mb4_general_ci COMMENT '表单配置',
  `assignee_type` varchar(64) COLLATE utf8mb4_general_ci DEFAULT 'user' COMMENT '处理人类型：user-指定用户，deptManager-部门负责人，position-岗位，variable-变量',
  `assignee` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '处理人：用户 ID/角色编码/变量名',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` tinyint DEFAULT '0' COMMENT '逻辑删除标志：0-正常，1-删除',
  PRIMARY KEY (`binding_id`),
  KEY `idx_process_key` (`process_definition_key`),
  KEY `idx_task_key` (`task_definition_key`),
  KEY `idx_form_key` (`form_key`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='工作流表单绑定表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

