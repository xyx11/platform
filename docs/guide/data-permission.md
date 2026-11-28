# 数据权限系统设计文档

## 概述

本系统实现了基于 RBAC 的数据权限控制机制，支持细粒度的数据访问控制。通过自定义 MyBatis Plus 拦截器和 Spring AOP 切面，实现对数据库查询操作的数据权限过滤。

## 核心组件

### 1. DataScopeInterceptor（数据权限拦截器）

- 继承 MyBatis Plus 的 InnerInterceptor
- 在 SQL 执行前动态添加数据权限过滤条件
- 支持基于用户角色、部门等维度的权限控制

### 2. DataScopeAspect（数据权限切面）

- 基于 Spring AOP 实现
- 可用于标记需要进行数据权限控制的方法
- 提供注解驱动的数据权限控制能力

### 3. DataScopeService（数据权限服务）

- 核心业务逻辑处理类
- 提供 SpEL 表达式解析和执行功能
- 管理用户权限信息

### 4. DataScopeUtil（工具类）

- 工具方法集合，支持 SpEL 上下文构建等操作

## 权限控制策略

### 1. 基于角色的访问控制（RBAC）

系统基于角色进行数据权限划分：
- 超级管理员：可访问所有数据
- 普通用户：只能访问自己或下属部门的数据
- 特定角色：根据业务需求配置特定数据访问权限

### 2. SpEL 表达式支持

通过 Spring Expression Language（SpEL）实现灵活的权限控制规则：
```java
// 示例 SpEL 表达式
@DataScope("userId == #userId")
public List<User> selectUserList(User user) {
    return userMapper.selectUserList(user);
}
```

### 3. 多维度权限控制

支持基于以下维度的数据权限控制：
- 用户 ID
- 部门 ID
- 角色 ID
- 租户 ID（私有化单租户）

## 使用方式

### 1. 在 Mapper 方法上添加注解

```java
@DataScope("deptId in #user.deptIds")
public List<User> selectUserList(User user) {
    return userMapper.selectUserList(user);
}
```

### 2. 配置数据权限规则

在数据库中配置相应的权限规则，系统将根据用户角色和当前上下文自动应用过滤条件。

## 实现细节

### SQL 拦截与改写

拦截器会在执行 SQL 前：
1. 解析目标表和查询条件
2. 根据当前用户权限构建过滤条件
3. 动态修改原始 SQL 语句，添加 WHERE 条件

### 权限上下文管理

通过以下方式获取用户权限信息：
- 从 Sa-Token 中获取当前登录用户信息
- 查询用户关联的角色和部门信息
- 构建 SpEL 执行上下文环境

## 性能优化

1. **缓存机制**：对常用权限规则进行缓存，避免重复计算
2. **延迟加载**：仅在需要时才进行权限校验
3. **SQL 优化**：确保添加的过滤条件不会影响查询性能

## 扩展性

该系统设计具有良好的扩展性：
- 可轻松增加新的权限控制维度
- 支持自定义权限规则表达式
- 可集成更多认证框架和权限模型