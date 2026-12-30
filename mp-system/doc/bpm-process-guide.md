# BPM流程配置指南

## 1. 概述

本指南详细说明了数据权限规则系统的BPM（业务流程管理）流程配置功能，该功能允许用户通过完全页面化的界面来配置任意复杂的权限控制流程，类似于WebDynpro for Java的状态机流程设计能力。

## 2. 功能特性

### 2.1 可视化流程设计器
- 拖拽式节点设计
- 支持多种流程节点类型
- 实时预览功能
- 响应式布局

### 2.2 流程节点类型
- **开始节点**：流程的起始点
- **结束节点**：流程的终止点
- **决策节点**：基于条件判断的分支
- **任务节点**：具体的权限检查任务
- **子流程节点**：嵌套的复杂流程

### 2.3 配置灵活性
- 支持复杂的权限逻辑组合
- 可配置多个并行分支
- 支持循环和递归流程
- 灵活的状态转换规则

## 3. 流程设计原理

### 3.1 状态机模型
系统基于状态机模型实现流程控制：
```
[开始节点] → [决策节点] → [任务节点] → [结束节点]
     ↘               ↘
    [分支1]          [分支2]
     ↓                ↓
[任务节点]      [子流程节点]
     ↓                ↓
[结束节点]      [结束节点]
```

### 3.2 节点属性
每个节点包含以下属性：
- **节点ID**：唯一标识符
- **节点类型**：决定节点行为
- **条件表达式**：决策节点的判断条件
- **执行逻辑**：任务节点的具体操作
- **连接关系**：与其他节点的流向

## 4. 配置步骤

### 4.1 创建新流程
1. 进入系统管理 → 数据权限流程 → 流程管理
2. 点击"新增流程"按钮
3. 填写流程基本信息（名称、描述等）
4. 点击"打开设计器"进入可视化配置

### 4.2 流程设计操作
1. **添加节点**：从元素面板拖拽节点到画布
2. **连接节点**：点击源节点，然后点击目标节点
3. **编辑属性**：双击节点或在属性面板修改参数
4. **保存流程**：点击保存按钮确认配置

### 4.3 节点配置示例
#### 决策节点配置：
```json
{
  "id": "decision_001",
  "type": "decision",
  "name": "用户角色判断",
  "condition": "#user.role == 'admin'",
  "outcomes": [
    {
      "label": "管理员",
      "target": "task_002"
    },
    {
      "label": "普通用户",
      "target": "task_003"
    }
  ]
}
```

#### 任务节点配置：
```json
{
  "id": "task_002",
  "type": "task",
  "name": "检查部门权限",
  "action": "check_dept_permission",
  "parameters": {
    "deptId": "#user.deptId",
    "requiredDept": "#request.deptId"
  }
}
```

## 5. 使用场景

### 5.1 复杂权限控制
```json
{
  "processName": "用户数据访问控制",
  "nodes": [
    {
      "id": "start",
      "type": "start",
      "name": "开始"
    },
    {
      "id": "decision_role",
      "type": "decision",
      "name": "角色判断",
      "condition": "#user.role"
    },
    {
      "id": "task_admin",
      "type": "task",
      "name": "管理员权限检查"
    },
    {
      "id": "task_user",
      "type": "task",
      "name": "用户权限检查"
    },
    {
      "id": "end",
      "type": "end",
      "name": "结束"
    }
  ]
}
```

### 5.2 多级审批流程
```json
{
  "processName": "多级数据审批",
  "nodes": [
    {
      "id": "start",
      "type": "start"
    },
    {
      "id": "approval_level1",
      "type": "decision",
      "condition": "#request.amount < 10000"
    },
    {
      "id": "approval_level2",
      "type": "task",
      "action": "send_to_manager"
    },
    {
      "id": "approval_level3",
      "type": "task",
      "action": "send_to_director"
    }
  ]
}
```

## 6. API接口说明

### 6.1 流程管理API
```http
GET /system/data-permission-process/list          # 获取流程列表
POST /system/data-permission-process              # 创建新流程
PUT /system/data-permission-process               # 更新流程
DELETE /system/data-permission-process/{id}       # 删除流程
GET /system/data-permission-process/{id}          # 获取流程详情
```

### 6.2 流程定义格式
```json
{
  "processName": "示例流程",
  "description": "这是一个示例流程",
  "status": 1,
  "nodes": [
    {
      "id": "node_001",
      "type": "start",
      "name": "开始节点"
    },
    {
      "id": "node_002",
      "type": "task",
      "name": "任务节点",
      "action": "check_permission",
      "parameters": {}
    }
  ],
  "edges": [
    {
      "source": "node_001",
      "target": "node_002"
    }
  ]
}
```

## 7. 安全与验证

### 7.1 流程安全检查
- 防止循环引用
- 验证节点连接完整性
- 检查条件表达式语法
- 确保流程逻辑正确性

### 7.2 权限控制
- 只有管理员可以创建和修改流程
- 流程必须通过验证才能启用
- 支持流程版本管理

## 8. 性能优化

### 8.1 缓存机制
- 流程定义缓存
- 节点属性缓存
- 执行结果缓存

### 8.2 数据库优化
- 合理的索引配置
- 流程定义分表存储
- 定期清理历史版本

## 9. 故障处理

### 9.1 常见问题
1. **流程保存失败**：检查JSON格式是否正确
2. **节点连接异常**：验证节点类型兼容性
3. **性能下降**：优化复杂流程结构

### 9.2 监控告警
```yaml
monitoring:
  process:
    - name: "流程执行时间"
      threshold: 5000 # 毫秒
      alert: true
    - name: "流程验证失败"
      threshold: 10 # 次/小时
      alert: true
```

## 10. 版本升级

### 10.1 向后兼容
系统保证向后兼容性，升级时不会影响现有流程。

### 10.2 功能扩展
- 支持更多节点类型
- 增强的可视化工具
- 更智能的流程推荐

通过本指南，您可以完全使用页面化的方式配置任意复杂的权限控制流程，无需编写任何代码即可实现企业级的数据权限管理需求。