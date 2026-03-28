-- 创建数据库表结构
CREATE DATABASE IF NOT EXISTS micro_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE micro_platform;

-- 工作流表单绑定表
CREATE TABLE IF NOT EXISTS `workflow_form_binding` (
  `binding_id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  `process_definition_key` varchar(64) NOT NULL COMMENT '流程定义 Key',
  `process_definition_name` varchar(255) DEFAULT NULL COMMENT '流程定义名称',
  `task_definition_key` varchar(64) DEFAULT NULL COMMENT '任务定义 Key（启动表单为空）',
  `task_name` varchar(255) DEFAULT NULL COMMENT '任务名称',
  `form_key` varchar(64) NOT NULL COMMENT '表单 Key',
  `form_name` varchar(255) DEFAULT NULL COMMENT '表单名称',
  `form_type` tinyint NOT NULL DEFAULT '1' COMMENT '表单类型：1-启动表单，2-办理表单',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-停用，1-启用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `form_schema` text COMMENT '表单 Schema（JSON）',
  `form_config` text COMMENT '表单配置（JSON）',
  `assignee_type` varchar(50) DEFAULT NULL COMMENT '处理人类型：user-指定用户，deptManager-部门负责人，position-岗位，variable-变量',
  `assignee` varchar(255) DEFAULT NULL COMMENT '处理人：用户 ID/角色编码/变量名',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` tinyint DEFAULT '0' COMMENT '逻辑删除标志：0-正常，1-删除',
  PRIMARY KEY (`binding_id`),
  KEY `idx_process_key` (`process_definition_key`),
  KEY `idx_task_key` (`task_definition_key`),
  KEY `idx_form_key` (`form_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='工作流表单绑定表';

-- 表单定义表
CREATE TABLE IF NOT EXISTS `form_definition` (
  `form_id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  `form_code` varchar(64) NOT NULL COMMENT '表单编码',
  `form_name` varchar(255) NOT NULL COMMENT '表单名称',
  `form_schema` text COMMENT '表单 Schema（JSON）',
  `form_config` text COMMENT '表单配置（JSON）',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` tinyint DEFAULT '0' COMMENT '逻辑删除标志：0-正常，1-删除',
  PRIMARY KEY (`form_id`),
  UNIQUE KEY `uk_form_code` (`form_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='表单定义表';

-- 流程定义表（简化版）
CREATE TABLE IF NOT EXISTS `act_re_procdef` (
  `ID_` varchar(64) NOT NULL,
  `REV_` int DEFAULT NULL,
  `CATEGORY_` varchar(255) DEFAULT NULL,
  `NAME_` varchar(255) DEFAULT NULL,
  `KEY_` varchar(255) NOT NULL,
  `VERSION_` int NOT NULL,
  `DEPLOYMENT_ID_` varchar(64) DEFAULT NULL,
  `RESOURCE_NAME_` varchar(4000) DEFAULT NULL,
  `DGRM_RESOURCE_NAME_` varchar(4000) DEFAULT NULL,
  `DESCRIPTION_` varchar(4000) DEFAULT NULL,
  `HAS_START_FORM_` tinyint DEFAULT NULL,
  `HAS_GRAPHICAL_NOTATION_` tinyint DEFAULT NULL,
  `SUSPENSION_STATE_` int DEFAULT NULL,
  `TENANT_ID_` varchar(255) DEFAULT NULL,
  `ENGINE_VERSION_` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  UNIQUE KEY `ACT_UNIQ_PROCDEF` (`KEY_`,`VERSION_`,`TENANT_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='流程定义表';

-- 流程实例表（简化版）
CREATE TABLE IF NOT EXISTS `act_ru_execution` (
  `ID_` varchar(64) NOT NULL,
  `REV_` int DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) DEFAULT NULL,
  `BUSINESS_KEY_` varchar(255) DEFAULT NULL,
  `PARENT_ID_` varchar(64) DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) DEFAULT NULL,
  `SUPER_EXEC_` varchar(64) DEFAULT NULL,
  `ACT_ID_` varchar(255) DEFAULT NULL,
  `IS_ACTIVE_` tinyint DEFAULT NULL,
  `IS_CONCURRENT_` tinyint DEFAULT NULL,
  `IS_SCOPE_` tinyint DEFAULT NULL,
  `IS_EVENT_SCOPE_` tinyint DEFAULT NULL,
  `IS_MI_ROOT_` tinyint DEFAULT NULL,
  `SUSPENSION_STATE_` int DEFAULT NULL,
  `CACHED_ENT_STATE_` int DEFAULT NULL,
  `TENANT_ID_` varchar(255) DEFAULT NULL,
  `NAME_` varchar(255) DEFAULT NULL,
  `LOCK_TIME_` datetime DEFAULT NULL,
  `IS_COUNT_ENABLED_` tinyint DEFAULT NULL,
  `VAR_COUNT_` int DEFAULT NULL,
  `TASK_COUNT_` int DEFAULT NULL,
  `EVENT_SUBSCR_COUNT_` int DEFAULT NULL,
  `CALLBACK_ID_` varchar(255) DEFAULT NULL,
  `CALLBACK_TYPE_` varchar(255) DEFAULT NULL,
  `REFERENCE_ID_` varchar(255) DEFAULT NULL,
  `REFERENCE_TYPE_` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='流程实例表';

-- 任务表（简化版）
CREATE TABLE IF NOT EXISTS `act_ru_task` (
  `ID_` varchar(64) NOT NULL,
  `REV_` int DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) DEFAULT NULL,
  `NAME_` varchar(255) DEFAULT NULL,
  `PARENT_TASK_ID_` varchar(64) DEFAULT NULL,
  `DESCRIPTION_` varchar(4000) DEFAULT NULL,
  `TASK_DEF_KEY_` varchar(255) DEFAULT NULL,
  `OWNER_` varchar(255) DEFAULT NULL,
  `ASSIGNEE_` varchar(255) DEFAULT NULL,
  `DELEGATION_` varchar(255) DEFAULT NULL,
  `PRIORITY_` int DEFAULT NULL,
  `CREATE_TIME_` datetime DEFAULT NULL,
  `DUE_DATE_` datetime DEFAULT NULL,
  `SUSPENSION_STATE_` int DEFAULT NULL,
  `TENANT_ID_` varchar(255) DEFAULT NULL,
  `FORM_KEY_` varchar(255) DEFAULT NULL,
  `CLAIM_TIME_` datetime DEFAULT NULL,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='任务表';