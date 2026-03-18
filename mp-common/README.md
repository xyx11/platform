# MP Common - 公共模块

`mp-common` 模块包含各个微服务共享的公共组件和工具类，为整个平台提供基础支撑能力。

## 模块结构

```
mp-common/
├── mp-common-core/          # 核心模块 - 工具类、注解、切面
├── mp-common-redis/         # Redis 模块 - Redis 操作封装
├── mp-common-security/      # 安全模块 - Sa-Token 集成
├── mp-common-log/           # 日志模块 - 统一日志记录
├── mp-common-swagger/       # Swagger 模块 - OpenAPI 文档配置
└── pom.xml
```

## 快速开始

### Maven 依赖

```xml
<dependencies>
    <!-- 核心模块（必选） -->
    <dependency>
        <groupId>com.micro.platform</groupId>
        <artifactId>mp-common-core</artifactId>
        <version>1.0.0</version>
    </dependency>

    <!-- Redis 工具（可选） -->
    <dependency>
        <groupId>com.micro.platform</groupId>
        <artifactId>mp-common-redis</artifactId>
        <version>1.0.0</version>
    </dependency>

    <!-- 安全认证（必选） -->
    <dependency>
        <groupId>com.micro.platform</groupId>
        <artifactId>mp-common-security</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

---

## 子模块详情

### mp-common-core

核心工具模块，提供通用的工具类、注解和切面。

**主要功能**:
- 注解系统：@OperationLog, @Cacheable, @RateLimit, @DataMask 等
- AOP 切面：操作日志、缓存、限流、数据脱敏等
- 工具类：IdGenerator, CollectionUtils, HttpUtils, ExcelUtils 等
- 实体类：通用实体和 VO 类
- 枚举类：通用枚举定义
- 异常处理：全局异常处理器

**详细文档**: [mp-common-core README](./mp-common-core/README.md)

---

### mp-common-redis

Redis 工具模块，提供 Redis 操作封装。

**主要功能**:
- RedisUtils: Redis 通用操作工具
- RedisConfig: Redis 自动配置
- RedisTemplate: 序列化配置
- Cache 管理：缓存操作封装

**使用示例**:
```java
@Autowired
private RedisUtils redisUtils;

// 字符串操作
redisUtils.set("key", "value", 300);
String value = redisUtils.get("key");

// Hash 操作
redisUtils.hSet("user:1001", "name", "张三");
String name = redisUtils.hGet("user:1001", "name");

// 分布式锁
RLock lock = redisUtils.getLock("lock:order:123");
lock.lock();
try {
    // 业务逻辑
} finally {
    lock.unlock();
}
```

---

### mp-common-security

安全认证模块，集成 Sa-Token 权限框架。

**主要功能**:
- Sa-Token 自动配置
- 登录认证接口
- 权限验证接口
- 用户上下文管理

**使用示例**:
```java
// 检查是否登录
if (StpUtil.isLogin()) {
    Long userId = StpUtil.getLoginIdAsLong();
}

// 检查权限
if (StpUtil.hasPermission("system:user:add")) {
    // 有权限
}

// 检查角色
if (StpUtil.hasRole("admin")) {
    // 管理员
}
```

---

### mp-common-log

日志工具模块，提供统一的日志记录功能。

**主要功能**:
- 统一日志格式
- 日志切面
- 日志工具类
- 日志异步存储

**使用示例**:
```java
// 注入日志
@Slf4j
public class UserService {
    public void addUser(User user) {
        log.info("新增用户：{}", user.getUserName());
        // 业务逻辑
    }
}
```

---

### mp-common-swagger

Swagger 文档模块，提供 OpenAPI 3.0 文档配置。

**主要功能**:
- Knife4j 集成
- OpenAPI 3.0 配置
- 文档聚合
- 认证信息展示

**配置示例**:
```yaml
swagger:
  enabled: true
  title: Micro Platform API
  description: 微服务开发平台 API 文档
  version: 1.0.0
  author: Micro Platform Team
```

**使用示例**:
```java
@Tag(name = "用户管理 API")
@RestController
@RequestMapping("/user")
public class UserController {

    @Operation(summary = "获取用户列表")
    @GetMapping("/list")
    public Result<List<User>> list() {
        // ...
    }
}
```

---

## 模块依赖关系

```
mp-common-core          # 核心模块（无依赖）
    ├── mp-common-redis      # 依赖 core
    ├── mp-common-security   # 依赖 core, redis
    ├── mp-common-log        # 依赖 core, redis, security
    └── mp-common-swagger    # 依赖 core, security
```

## 快速参考

### 常用注解

| 注解 | 说明 | 示例 |
|------|------|------|
| @OperationLog | 操作日志 | `@OperationLog(module = "用户管理", type = OperationType.CREATE)` |
| @Cacheable | 方法缓存 | `@Cacheable(value = "users", key = "#userId", expire = 300)` |
| @CacheEvict | 删除缓存 | `@CacheEvict(value = "users", key = "#user.id")` |
| @RateLimit | 限流控制 | `@RateLimit(permitsPerSecond = 10.0)` |
| @PreventDuplicate | 防重提交 | `@PreventDuplicate(key = "#orderNo", expire = 5000)` |
| @DataMask | 数据脱敏 | `@DataMask(type = MaskType.PHONE)` |
| @Dict | 字典翻译 | `@Dict(type = "user_sex")` |
| @AsyncExecute | 异步执行 | `@AsyncExecute` |

### 常用工具类

| 工具类 | 说明 |
|--------|------|
| IdGenerator | 分布式 ID 生成器 |
| CollectionUtils | 集合操作工具 |
| HttpUtils | HTTP 客户端 |
| ExcelUtils | Excel 导入导出 |
| DictUtils | 字典翻译工具 |
| DateUtils | 日期时间工具 |
| SpElUtils | SpEL 表达式工具 |

---

## 相关文档

- [mp-common-core 详细文档](./mp-common-core/README.md)
- [工具类参考](../docs/guide/utils-reference.md)
- [注解参考](../docs/guide/annotations.md)
- [AOP 切面](../docs/guide/aop-aspects.md)
- [开发指南](../docs/guide/development-guide.md)