-- 为 workflow_form_binding 表添加处理人配置字段
ALTER TABLE `workflow_form_binding`
ADD COLUMN `assignee_type` varchar(64) DEFAULT 'user' COMMENT '处理人类型：user-指定用户，deptManager-部门负责人，position-岗位，variable-变量' AFTER `form_config`,
ADD COLUMN `assignee` varchar(255) DEFAULT NULL COMMENT '处理人：用户 ID/角色编码/变量名' AFTER `assignee_type`;

-- 更新现有记录的默认值
UPDATE `workflow_form_binding` SET `assignee_type` = 'user' WHERE `assignee_type` IS NULL;
