# 请假流程设计示例

## 1. 流程概述

本示例展示如何使用数据权限规则系统的BPM流程配置功能设计一个完整的请假审批流程。该流程包含多个审批层级和条件判断，完全通过页面化配置实现。

## 2. 流程目标

实现一个智能的请假审批流程：
- 员工提交请假申请
- 根据请假时长自动分配审批人
- 支持多级审批（部门经理→人事→总经理）
- 支持特殊情况下直接上级审批
- 数据权限控制（只能查看自己的申请）

## 3. 流程设计

### 3.1 流程节点配置

#### 开始节点
```
{
  "id": "start_001",
  "type": "start",
  "name": "请假申请开始",
  "description": "员工发起请假申请"
}
```

#### 请假信息收集节点
```
{
  "id": "task_002",
  "type": "task",
  "name": "填写请假信息",
  "action": "collect_leave_info",
  "parameters": {
    "required_fields": ["startDate", "endDate", "leaveType", "reason"],
    "allow_edit": true
  }
}
```

#### 请假时长判断节点
```
{
  "id": "decision_003",
  "type": "decision",
  "name": "请假时长判断",
  "condition": "#request.leaveDays",
  "outcomes": [
    {
      "label": "1-3天",
      "target": "approval_dept_manager"
    },
    {
      "label": "4-7天",
      "target": "approval_hr"
    },
    {
      "label": "大于7天",
      "target": "approval_director"
    }
  ]
}
```

#### 部门经理审批
```
{
  "id": "task_004",
  "type": "task",
  "name": "部门经理审批",
  "action": "approve_by_dept_manager",
  "parameters": {
    "approval_required": true,
    "notify_approver": true
  }
}
```

#### 人事审批
```
{
  "id": "task_005",
  "type": "task",
  "name": "人事审批",
  "action": "approve_by_hr",
  "parameters": {
    "approval_required": true,
    "validate_leave_rules": true
  }
}
```

#### 总经理审批
```
{
  "id": "task_006",
  "type": "task",
  "name": "总经理审批",
  "action": "approve_by_director",
  "parameters": {
    "approval_required": true,
    "notify_all": true
  }
}
```

#### 结束节点
```
{
  "id": "end_007",
  "type": "end",
  "name": "流程结束",
  "description": "请假申请完成"
}
```

## 4. 完整流程定义

```json
{
  "processName": "员工请假审批流程",
  "description": "完整的员工请假审批流程，包含多级审批和条件判断",
  "status": 1,
  "nodes": [
    {
      "id": "start_001",
      "type": "start",
      "name": "请假申请开始",
      "properties": {}
    },
    {
      "id": "task_002",
      "type": "task",
      "name": "填写请假信息",
      "action": "collect_leave_info",
      "parameters": {
        "required_fields": ["startDate", "endDate", "leaveType", "reason"],
        "allow_edit": true
      }
    },
    {
      "id": "decision_003",
      "type": "decision",
      "name": "请假时长判断",
      "condition": "#request.leaveDays",
      "outcomes": [
        {
          "label": "1-3天",
          "target": "approval_dept_manager"
        },
        {
          "label": "4-7天",
          "target": "approval_hr"
        },
        {
          "label": "大于7天",
          "target": "approval_director"
        }
      ]
    },
    {
      "id": "approval_dept_manager",
      "type": "task",
      "name": "部门经理审批",
      "action": "approve_by_dept_manager",
      "parameters": {
        "approval_required": true,
        "notify_approver": true
      }
    },
    {
      "id": "approval_hr",
      "type": "task",
      "name": "人事审批",
      "action": "approve_by_hr",
      "parameters": {
        "approval_required": true,
        "validate_leave_rules": true
      }
    },
    {
      "id": "approval_director",
      "type": "task",
      "name": "总经理审批",
      "action": "approve_by_director",
      "parameters": {
        "approval_required": true,
        "notify_all": true
      }
    },
    {
      "id": "end_007",
      "type": "end",
      "name": "流程结束",
      "description": "请假申请完成"
    }
  ],
  "edges": [
    {
      "source": "start_001",
      "target": "task_002"
    },
    {
      "source": "task_002",
      "target": "decision_003"
    },
    {
      "source": "decision_003",
      "target": "approval_dept_manager",
      "condition": "#request.leaveDays <= 3"
    },
    {
      "source": "decision_003",
      "target": "approval_hr",
      "condition": "#request.leaveDays > 3 && #request.leaveDays <= 7"
    },
    {
      "source": "decision_003",
      "target": "approval_director",
      "condition": "#request.leaveDays > 7"
    },
    {
      "source": "approval_dept_manager",
      "target": "end_007"
    },
    {
      "source": "approval_hr",
      "target": "end_007"
    },
    {
      "source": "approval_director",
      "target": "end_007"
    }
  ]
}
```

## 5. 权限控制配置

### 5.1 数据权限规则
```sql
-- 员工只能查看自己的请假记录
INSERT INTO sys_data_permission_rule (
    role_id, menu_id, table_name, permission_type, 
    rule_expression, status, remark
) VALUES (
    2, 1002, 'leave_application', 1,
    '#userId == #request.userId', 1, '普通员工只能查看自己的请假记录'
);

-- 部门经理可以查看部门员工的请假记录
INSERT INTO sys_data_permission_rule (
    role_id, menu_id, table_name, permission_type, 
    rule_expression, status, remark
) VALUES (
    3, 1002, 'leave_application', 1,
    '#deptId in #user.getSubDeptIds()', 1, '部门经理可查看下属部门的请假记录'
);
```

### 5.2 流程权限控制
```sql
-- 审批人角色权限规则
INSERT INTO sys_data_permission_rule (
    role_id, menu_id, table_name, permission_type, 
    rule_expression, status, remark
) VALUES (
    4, 1002, 'leave_application', 1,
    '#userId in #request.approverIds', 1, '审批人角色可处理相关请假申请'
);
```

## 6. 页面化配置验证

### 6.1 配置步骤
1. 进入系统管理 → 数据权限流程 → 流程管理
2. 点击"新增流程"
3. 填写流程名称："员工请假审批流程"
4. 点击"打开设计器"
5. 从元素面板拖拽节点到画布：
   - 开始节点（圆形）
   - 任务节点（矩形）
   - 决策节点（菱形）
   - 结束节点（双圆圈）
6. 连接节点并配置属性
7. 点击"保存流程"

### 6.2 节点属性配置示例

#### 决策节点配置：
```
条件表达式：#request.leaveDays
分支1：1-3天 → 部门经理审批
分支2：4-7天 → 人事审批  
分支3：大于7天 → 总经理审批
```

#### 任务节点配置：
```
任务类型：审批任务
通知设置：启用审批人通知
验证规则：启用请假规则验证
```

## 7. 实际应用效果

### 7.1 流程执行逻辑
1. 员工提交请假申请
2. 系统自动计算请假天数
3. 根据天数判断审批层级：
   - ≤3天：部门经理审批
   - 4-7天：人事审批
   - >7天：总经理审批
4. 审批人收到通知并处理
5. 流程完成后更新状态

### 7.2 权限控制效果
- 员工只能查看和编辑自己的申请
- 部门经理可以查看下属的申请
- 审批人只能处理分配给自己的申请
- 系统自动验证审批权限

## 8. 验证结果

通过页面化配置，成功实现了以下功能：
- ✅ 完全可视化流程设计
- ✅ 支持复杂的条件判断
- ✅ 多级审批流程控制
- ✅ 数据权限自动控制
- ✅ 无需编写任何代码
- ✅ 可随时修改和优化流程

这个请假流程示例充分验证了系统通过目标页面配置实现复杂业务流程的能力，用户可以轻松创建、修改和管理任意复杂的权限控制流程。