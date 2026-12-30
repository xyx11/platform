# 数据权限规则 API 文档

## 1. 概述

本API用于管理数据权限规则，包括规则的增删改查以及测试和验证功能。

## 2. 接口列表

### 2.1 测试数据权限规则

**请求URL**: `POST /system/data-permission-rule/test`

**请求参数**:

```json
{
  "expression": "字符串",
  "contextVariables": {
    "key1": "value1",
    "key2": "value2"
  }
}
```

**响应示例**:

```json
{
  "passed": true,
  "message": "表达式测试通过",
  "result": "测试结果：表达式执行成功"
}
```

### 2.2 验证表达式语法

**请求URL**: `POST /system/data-permission-rule/validate-expression`

**请求参数**:

```json
{
  "expression": "字符串",
  "contextVariables": {
    "key1": "value1",
    "key2": "value2"
  }
}
```

**响应示例**:

```json
{
  "valid": true,
  "message": "表达式语法正确",
  "error": null
}
```

## 3. 表达式验证规则

### 3.1 基本要求
- 表达式不能为空
- 表达式长度不能超过1000字符
- 表达式必须以字母、数字或括号开头

### 3.2 安全检查
- 禁止包含JavaScript函数调用（javascript:, eval, setTimeout等）
- 禁止包含SQL注入关键字（select, insert, update, delete等）
- 括号必须正确匹配

## 4. 常用表达式示例

### 4.1 基本比较
```
#userId == 1
#deptId == #request.deptId
#userId == 1 && #deptId == 2
```

### 4.2 字符串操作
```
#user.getName().startsWith("张")
#user.getEmail().contains("@company.com")
```

### 4.3 集合操作
```
#roleIds.contains(3)
#deptIds.contains(#request.deptId)
```

## 5. 开发说明

### 5.1 表达式语法
支持SpEL（Spring Expression Language）语法，包括：
- 变量引用：`#userId`, `#deptId`
- 运算符：`==`, `!=`, `<`, `>`, `<=`, `>=`, `&&`, `||`, `!`
- 方法调用：`#user.getName()`, `#dept.getSubDeptIds()`
- 字符串操作：`contains()`, `startsWith()`, `endsWith()`

### 5.2 安全注意事项
- 所有表达式在执行前都会进行语法和安全验证
- 禁止执行任何JavaScript代码
- 禁止SQL注入攻击