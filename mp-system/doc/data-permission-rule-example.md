# 数据权限规则使用示例

## 1. 概述

本文档提供了数据权限规则的详细使用示例，帮助开发人员和系统管理员更好地理解和应用数据权限控制功能。

## 2. 基础表达式示例

### 2.1 用户ID匹配
```spel
#userId == 1
```
说明：只有用户ID为1的用户才能访问该数据。

### 2.2 多条件组合
```spel
#userId == 1 && #deptId == 2
```
说明：用户ID为1且部门ID为2时才能访问数据。

### 2.3 字符串匹配
```spel
#user.getName().startsWith("张")
```
说明：用户名以"张"开头的用户可以访问。

## 3. 高级表达式示例

### 3.1 集合操作
```spel
#deptIds.contains(#request.deptId)
```
说明：当前用户的部门ID包含请求中的部门ID。

```spel
#roleIds.contains(3)
```
说明：用户角色ID包含3的用户可以访问。

### 3.2 时间条件
```spel
#createTime >= #request.startDate
```
说明：创建时间大于等于请求开始日期的数据。

```spel
#updateTime <= #request.endDate && #status == 'published'
```
说明：更新时间小于等于结束日期且状态为已发布的数据。

### 3.3 复杂逻辑
```spel
(#userId == 1 || #deptId == 2) && #status != 'deleted'
```
说明：用户ID为1或部门ID为2，且状态不为删除的数据。

## 4. 实际应用场景

### 4.1 用户个人数据访问
```spel
#userId == #request.userId
```
说明：用户只能查看自己的数据。

### 4.2 部门数据访问
```spel
#deptId == #user.getDeptId()
```
说明：用户只能查看自己部门的数据。

### 4.3 上级部门数据访问
```spel
#deptId in #user.getSubDeptIds()
```
说明：用户可以查看下属部门的数据。

### 4.4 角色权限控制
```spel
#roles.contains('admin') || #userId == #request.ownerId
```
说明：管理员或数据所有者可以访问。

## 5. 表达式验证规则

### 5.1 安全检查
- 禁止包含JavaScript函数调用（javascript:, eval, setTimeout等）
- 禁止包含SQL注入关键字（select, insert, update, delete等）
- 表达式长度不能超过1000字符

### 5.2 语法检查
- 括号必须正确匹配
- 表达式必须以字母、数字或括号开头
- 支持SpEL标准语法

## 6. 测试用例

### 6.1 成功测试
```json
{
  "expression": "#userId == 1 && #deptId == #request.deptId",
  "contextVariables": {
    "userId": 1,
    "deptId": 2,
    "request": {
      "deptId": 2
    }
  }
}
```

### 6.2 失败测试
```json
{
  "expression": "select * from users",
  "contextVariables": {}
}
```

## 7. 性能优化建议

### 7.1 避免复杂嵌套
```spel
#userId == 1 && #deptId == 2 && #status == 'active' && #createTime >= #startDate
```
说明：避免过长的表达式，影响性能。

### 7.2 合理使用索引
- 在经常用于权限控制的字段上建立索引
- 避免全表扫描

### 7.3 定期清理规则
- 清理无效的权限规则
- 合并相似的规则

## 8. 常见问题解决

### 8.1 表达式验证失败
检查：
- 括号是否匹配
- 是否包含不安全函数
- 字符串格式是否正确

### 8.2 测试结果不符合预期
检查：
- 上下文变量是否正确设置
- 表达式逻辑是否符合业务需求
- 数据库数据是否正确

### 8.3 性能问题
优化：
- 简化复杂表达式
- 合理设计权限规则
- 定期监控性能指标