# 数据权限系统架构设计

## 系统架构概览

数据权限控制系统作为微平台的核心安全组件，采用分层架构设计，与现有的 RBAC 权限模型无缝集成。

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   Controller    │    │   Service       │    │   Mapper        │
│  (DataScope)    │───▶│  (DataScope)    │───▶│  (MyBatis Plus) │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │
         │                       │                       │
         ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   DataScope     │    │   SpEL          │    │   SQL           │
│   Aspect        │    │   Evaluation    │    │   Interceptor   │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │
         │                       │                       │
         ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   Permission    │    │   Expression    │    │   Database      │
│   Rules         │    │   Context       │    │   Filtering     │
└─────────────────┘    └─────────────────┘    └─────────────────┘
```

## 核心组件交互

### 1. 数据权限注解层 (DataScope)

- **位置**: `com.micro.platform.common.core.annotation.DataScope`
- **作用**: 标记需要应用数据权限控制的方法或类
- **使用方式**:
```java
@DataScope("deptId in #user.deptIds")
public List<User> selectUserList(User user) {
    return userMapper.selectUserList(user);
}
```

### 2. 切面处理层 (DataScopeAspect)

- **位置**: `com.micro.platform.common.core.aspect.DataScopeAspect`
- **作用**:
  - 拦截标记了 @DataScope 注解的方法
  - 收集当前用户权限信息
  - 构建 SpEL 执行上下文
  - 动态修改 SQL 查询条件

### 3. 权限服务层 (DataScopeService)

- **位置**: `com.micro.platform.common.core.service.DataScopeService`
- **作用**:
  - 提供 SpEL 表达式解析和执行能力
  - 管理权限规则的获取和缓存
  - 处理用户权限信息的获取

### 4. SQL 拦截层 (DataScopeInterceptor)

- **位置**: `com.micro.platform.common.core.interceptor.DataScopeInterceptor`
- **作用**:
  - 继承 MyBatis Plus 的 InnerInterceptor
  - 在 SQL 执行前动态添加过滤条件
  - 支持复杂的权限控制逻辑

## 工作流程

### 1. 方法调用流程

```
[Controller]
    ↓
[Service] @DataScope 注解标记的方法
    ↓
[DataScopeAspect] 拦截并处理注解
    ↓
[DataScopeService] 获取权限规则和用户信息
    ↓
[DataScopeInterceptor] 动态修改 SQL 语句
    ↓
[MyBatis Plus] 执行带过滤条件的查询
```

### 2. 权限控制流程

1. **方法调用**: 用户访问受保护接口
2. **注解识别**: 检测 @DataScope 注解
3. **权限获取**: 从 Sa-Token 中获取用户信息
4. **规则解析**: 查询数据库中对应的权限规则
5. **表达式评估**: 使用 SpEL 解析权限条件
6. **SQL 修改**: 动态添加 WHERE 条件
7. **执行查询**: 返回过滤后的结果

## 数据流向

### 1. 用户认证信息获取

```java
// 从 Sa-Token 中获取当前用户
Long userId = StpUtil.getLoginIdAsLong();
String deptId = StpUtil.getExtra("deptId").toString();
List<String> deptIds = (List<String>) StpUtil.getExtra("deptIds");
```

### 2. 权限规则加载

```java
// 查询当前用户的角色权限规则
List<SysDataPermissionRule> rules = ruleMapper.selectByRoleAndMenu(roleId, menuId);
```

### 3. SQL 动态构建

```java
// 构建过滤条件
String filterCondition = "dept_id in (" + deptIds.stream().collect(Collectors.joining(",")) + ")";
// 应用于原始 SQL
sql += " WHERE " + filterCondition;
```

## 性能优化策略

### 1. 缓存机制

- **规则缓存**: 权限规则缓存30分钟
- **用户权限缓存**: 当前用户权限信息缓存5分钟
- **SQL 模板缓存**: 预编译的 SQL 模板缓存

### 2. 异步处理

- 复杂权限规则计算异步执行
- 权限信息预加载机制
- 批量查询优化

### 3. 索引优化

- 在权限控制字段上建立索引
- 对常用查询条件进行优化
- 避免全表扫描

## 安全特性

### 1. 权限验证

- 方法调用前进行权限检查
- 支持细粒度的访问控制
- 可配置的权限验证策略

### 2. 数据隔离

- 实现真正的数据隔离
- 防止越权访问
- 支持多租户场景

### 3. 审计日志

- 记录所有权限控制操作
- 跟踪权限变更历史
- 支持安全审计需求

## 扩展性设计

### 1. 插件化架构

- 可扩展的权限规则类型
- 支持自定义权限控制策略
- 模块化的设计便于维护

### 2. 配置驱动

- 基于配置的权限规则管理
- 支持运行时动态调整
- 灵活的权限控制参数

## 集成说明

### 1. 与现有模块集成

- **RBAC 模块**: 与用户、角色、菜单系统无缝集成
- **Sa-Token**: 基于 Sa-Token 的认证和授权
- **MyBatis Plus**: 基于 MyBatis Plus 的 SQL 拦截机制

### 2. 配置要求

```yaml
# application.yml 中的配置项
data-permission:
  enabled: true
  cache-timeout: 300000  # 缓存超时时间（毫秒）
  max-rule-size: 1000    # 最大规则数量
```

## 使用示例

### 1. 基础使用

```java
@Service
public class UserService {

    @DataScope("dept_id in #user.deptIds")
    public List<User> selectUserList(User user) {
        return userMapper.selectUserList(user);
    }
}
```

### 2. 复杂权限控制

```java
@Service
public class ReportService {

    @DataScope("((dept_id == #user.deptId && role_id != 1) || #user.roleId == 1)")
    public List<Report> selectReports(Report report) {
        return reportMapper.selectReports(report);
    }
}
```

## 监控与维护

### 1. 性能监控

- 权限控制执行时间统计
- 规则命中率分析
- 查询性能影响评估

### 2. 安全审计

- 权限变更记录
- 异常访问日志
- 合规性检查支持

## 故障排除

### 常见问题

1. **权限规则不生效**
   - 检查注解是否正确添加
   - 验证用户角色配置
   - 确认 SpEL 表达式语法

2. **性能下降**
   - 检查权限规则复杂度
   - 优化 SQL 查询语句
   - 调整缓存策略

3. **SQL 注入风险**
   - 所有动态条件都经过安全验证
   - 使用参数化查询
   - 严格的输入校验机制