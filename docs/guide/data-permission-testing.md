# 数据权限系统测试指南

## 概述

本测试指南提供了完整的数据权限系统验证方法，确保权限控制逻辑正确实现并符合预期行为。

## 测试环境准备

### 1. 基础配置

```yaml
# application-local.yml
data-permission:
  enabled: true
  debug: true
```

### 2. 测试数据准备

```sql
-- 创建测试用户和角色
INSERT INTO sys_user (id, username, password, dept_id) VALUES
(1001, 'admin', 'hashed_password', 1),
(1002, 'user1', 'hashed_password', 2),
(1003, 'user2', 'hashed_password', 3);

INSERT INTO sys_role (id, role_name, role_key) VALUES
(1, '超级管理员', 'admin'),
(2, '部门主管', 'dept_manager'),
(3, '普通员工', 'employee');

-- 用户角色关联
INSERT INTO sys_user_role (user_id, role_id) VALUES
(1001, 1),
(1002, 2),
(1003, 3);

-- 权限规则配置
INSERT INTO sys_data_permission_rule (
    role_id, menu_id, table_name, permission_type,
    data_filter, status, remark
) VALUES
(2, 1001, 'sys_user', 1, 'dept_id in #user.deptIds', 1, '部门主管可访问本部门及子部门用户'),
(3, 1001, 'sys_user', 1, 'id == #userId', 1, '普通员工只能查看自己的信息');
```

## 测试用例

### 1. 基础权限验证测试

```java
@SpringBootTest
class DataPermissionBasicTest {

    @Autowired
    private UserService userService;

    @Test
    void testAdminUserCanAccessAllData() {
        // 模拟超级管理员登录
        StpUtil.login(1001);

        List<User> users = userService.selectUserList(new User());

        // 超级管理员应该能访问所有用户数据
        assertThat(users).hasSizeGreaterThan(0);
    }

    @Test
    void testDeptManagerCanAccessDeptData() {
        // 模拟部门主管登录（部门ID为2）
        StpUtil.login(1002);

        List<User> users = userService.selectUserList(new User());

        // 部门主管只能访问部门2及其子部门的数据
        users.forEach(user -> {
            assertThat(user.getDeptId()).isIn(2L, 3L); // 假设部门3是部门2的子部门
        });
    }

    @Test
    void testNormalUserCanOnlyAccessOwnData() {
        // 模拟普通员工登录
        StpUtil.login(1003);

        List<User> users = userService.selectUserList(new User());

        // 普通员工只能访问自己的数据
        users.forEach(user -> {
            assertThat(user.getId()).isEqualTo(1003L);
        });
    }
}
```

### 2. SpEL 表达式验证测试

```java
@SpringBootTest
class DataPermissionSpelTest {

    @Autowired
    private IDataScopeService dataScopeService;

    @Test
    void testSimpleExpressionEvaluation() {
        Map<String, Object> context = DataScopeUtil.buildSpelContext(1001L, 2L, new Long[]{1L, 2L, 3L});

        boolean result = dataScopeService.evaluateSpelExpression("userId == 1001", context);
        assertTrue(result);
    }

    @Test
    void testComplexExpressionEvaluation() {
        Map<String, Object> context = DataScopeUtil.buildSpelContext(1002L, 2L, new Long[]{2L, 3L});

        // 测试部门范围查询
        boolean result = dataScopeService.evaluateSpelExpression("deptId in #user.deptIds", context);
        assertTrue(result);
    }

    @Test
    void testEmptyExpression() {
        Map<String, Object> context = DataScopeUtil.buildSpelContext(1001L, 1L, new Long[]{1L});

        boolean result = dataScopeService.evaluateSpelExpression("", context);
        assertTrue(result);
    }
}
```

### 3. SQL 拦截验证测试

```java
@SpringBootTest
class DataPermissionSqlInterceptorTest {

    @Autowired
    private UserService userService;

    @Test
    void testSqlInterception() {
        // 启用 SQL 日志监控
        // 验证生成的 SQL 包含正确的 WHERE 条件

        StpUtil.login(1002); // 部门主管登录
        List<User> users = userService.selectUserList(new User());

        // 实际验证可以通过监控 SQL 输出或数据库审计来确认
        // 生成的 SQL 应该包含类似: WHERE dept_id IN (2, 3)
    }
}
```

## 性能测试

### 1. 权限检查性能测试

```java
@SpringBootTest
class DataPermissionPerformanceTest {

    @Test
    void testPermissionCheckLatency() {
        // 测试权限检查的执行时间
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 1000; i++) {
            StpUtil.login(1001);
            List<User> users = userService.selectUserList(new User());
            StpUtil.logout();
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        // 权限检查总时间应小于预设阈值
        assertThat(duration).isLessThan(5000L); // 5秒内完成1000次权限检查
    }
}
```

### 2. 缓存命中测试

```java
@Test
void testPermissionRuleCaching() {
    // 验证权限规则是否正确缓存
    StpUtil.login(1001);

    // 第一次查询
    long start1 = System.nanoTime();
    List<User> users1 = userService.selectUserList(new User());
    long end1 = System.nanoTime();

    // 第二次查询（应该命中缓存）
    long start2 = System.nanoTime();
    List<User> users2 = userService.selectUserList(new User());
    long end2 = System.nanoTime();

    // 第二次查询应该更快
    assertThat(end2 - start2).isLessThan(end1 - start1);
}
```

## 安全测试

### 1. 权限绕过测试

```java
@Test
void testPermissionBypassAttempt() {
    // 尝试绕过权限控制的场景
    StpUtil.login(1003); // 普通员工登录

    // 直接调用不带注解的方法，应该不会应用权限控制
    // 但带有 @DataScope 注解的方法应该受到保护

    List<User> users = userService.selectUserList(new User());

    // 验证普通员工只能访问自己的数据
    assertThat(users).allSatisfy(user -> {
        assertThat(user.getId()).isEqualTo(1003L);
    });
}
```

### 2. SQL 注入防护测试

```java
@Test
void testSqlInjectionProtection() {
    // 测试 SpEL 表达式中的注入防护
    StpUtil.login(1001);

    User user = new User();
    user.setUsername("test' OR '1'='1"); // 恶意输入

    // 系统应该正确处理恶意输入，而不是执行注入攻击
    List<User> users = userService.selectUserList(user);

    // 验证结果符合预期
    assertThat(users).isNotNull();
}
```

## 监控测试

### 1. 权限控制日志验证

```java
@Test
void testPermissionControlLogging() {
    // 验证权限控制相关日志是否正确记录

    StpUtil.login(1002);
    List<User> users = userService.selectUserList(new User());

    // 检查是否有权限检查相关的日志输出
    // 可以通过日志级别或 Mock 方式验证
}
```

### 2. 异常处理测试

```java
@Test
void testInvalidExpressionHandling() {
    // 测试无效 SpEL 表达式的处理

    StpUtil.login(1001);

    try {
        // 使用无效的表达式配置权限规则
        // 系统应该优雅地处理异常，而不是崩溃
        List<User> users = userService.selectUserList(new User());
        assertThat(users).isNotNull();
    } catch (Exception e) {
        // 验证异常被正确处理
        fail("权限系统不应该因为无效表达式而崩溃");
    }
}
```

## 测试工具和技巧

### 1. 调试模式启用

```yaml
# application.yml
data-permission:
  debug: true
  log-level: DEBUG
```

### 2. SQL 监控配置

```java
// 在测试中启用 SQL 日志监控
@TestConfiguration
public class SqlMonitoringConfig {

    @Bean
    @Primary
    public SqlSessionFactory sqlSessionFactory() {
        // 配置 SQL 监控
        return new SqlSessionFactoryBuilder().build(configuration);
    }
}
```

### 3. Mock 用户上下文

```java
@Test
void testWithMockedUserContext() {
    // 使用 Mockito 模拟用户上下文
    when(StpUtil.getLoginIdAsLong()).thenReturn(1001L);
    when(StpUtil.getExtra("deptId")).thenReturn("2");

    List<User> users = userService.selectUserList(new User());

    // 验证权限控制逻辑
}
```

## 测试报告

### 1. 测试覆盖率要求

- **业务逻辑**：100% 覆盖
- **异常处理**：95% 覆盖
- **边界条件**：100% 覆盖

### 2. 性能指标

- **权限检查时间**：< 10ms
- **缓存命中率**：> 90%
- **系统响应时间**：无明显性能下降

## 故障排除指南

### 常见问题及解决方案

#### 1. 权限规则不生效

**可能原因**：
- 注解未正确添加
- 用户角色配置错误
- SpEL 表达式语法错误

**解决方法**：
```java
// 确保注解正确添加
@DataScope("deptId in #user.deptIds")
public List<User> selectUserList(User user) {
    return userMapper.selectUserList(user);
}
```

#### 2. 性能问题

**优化建议**：
- 检查权限规则复杂度
- 增加缓存策略
- 对常用查询进行索引优化

#### 3. 日志记录不完整

**配置检查**：
```yaml
logging:
  level:
    com.micro.platform.system: DEBUG
    com.micro.platform.common.core: DEBUG
```

## 总结

通过以上全面的测试方案，可以确保数据权限系统的正确性、安全性和性能。建议在每次功能更新后都进行完整回归测试，以保证系统的稳定运行。