# MP Common - 公共模块

`mp-common` 模块包含各个微服务共享的公共组件和工具类。

## 模块结构

```
mp-common/
├── mp-common-core/          # 核心模块
├── mp-common-redis/         # Redis 工具
├── mp-common-security/      # 安全认证
├── mp-common-log/           # 日志工具
├── mp-common-swagger/       # Swagger 配置
└── pom.xml
```

---

## mp-common-core

核心工具模块，提供通用的工具类、注解和切面。

### 主要功能

| 分类 | 说明 |
|------|------|
| 注解 | @OperationLog, @Cacheable, @RateLimit, @DataMask 等 |
| 切面 | 操作日志、缓存、限流、数据脱敏等 AOP 切面 |
| 工具类 | IdGenerator, CollectionUtils, HttpUtils, ExcelUtils 等 |
| 实体类 | 通用实体和 VO 类 |
| 枚举类 | 通用枚举定义 |
| 异常处理 | 全局异常处理器 |

**详细文档**: [mp-common-core README](./mp-common-core/README.md)

---

## mp-common-redis

Redis 工具模块，提供 Redis 操作封装。

### 主要功能

| 类名 | 说明 |
|------|------|
| RedisUtils | Redis 通用操作工具 |
| RedisConfig | Redis 配置类 |
| RedisService | Redis 服务封装 |

### 使用示例

```java
@Autowired
private RedisUtils redisUtils;

// 设置缓存
redisUtils.set("key", "value", 300);

// 获取缓存
String value = redisUtils.get("key");

// 删除缓存
redisUtils.delete("key");

// 设置哈希
redisUtils.hSet("hashKey", "field", "value");

// 获取哈希
Object field = redisUtils.hGet("hashKey", "field");
```

---

## mp-common-security

安全认证模块，集成 Sa-Token 权限框架。

### 主要功能

| 类名 | 说明 |
|------|------|
| SaTokenConfig | Sa-Token 配置 |
| PermissionService | 权限服务 |
| StpInterfaceImpl | Sa-Token 权限接口实现 |

### 使用示例

```java
// 检查是否登录
if (StpUtil.isLogin()) {
    // 已登录
}

// 检查是否有权限
if (StpUtil.hasPermission("system:user:add")) {
    // 有权限
}

// 获取当前用户 ID
Long userId = StpUtil.getLoginIdAsLong();
```

---

## mp-common-log

日志工具模块，提供统一的日志记录功能。

### 主要功能

| 类名 | 说明 |
|------|------|
| LogAspect | 日志切面 |
| LogUtils | 日志工具类 |
| LogConfig | 日志配置 |

### 使用示例

```java
// 记录日志
LogUtils.info("操作成功：{}", data);
LogUtils.error("操作失败：{}", error.getMessage(), error);
```

---

## mp-common-swagger

Swagger 文档模块，提供 OpenAPI 3.0 文档配置。

### 主要功能

| 类名 | 说明 |
|------|------|
| SwaggerConfig | Swagger 配置 |
| SwaggerProperties | Swagger 属性配置 |

### 使用示例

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

### 配置示例

```yaml
swagger:
  enabled: true
  title: Micro Platform API
  description: 微服务开发平台 API 文档
  version: 1.0.0
  author: xyx
```

---

## 依赖管理

### Maven 依赖

```xml
<!-- 核心模块 -->
<dependency>
    <groupId>com.micro.platform</groupId>
    <artifactId>mp-common-core</artifactId>
    <version>${project.version}</version>
</dependency>

<!-- Redis 工具 -->
<dependency>
    <groupId>com.micro.platform</groupId>
    <artifactId>mp-common-redis</artifactId>
    <version>${project.version}</version>
</dependency>

<!-- 安全认证 -->
<dependency>
    <groupId>com.micro.platform</groupId>
    <artifactId>mp-common-security</artifactId>
    <version>${project.version}</version>
</dependency>

<!-- Swagger -->
<dependency>
    <groupId>com.micro.platform</groupId>
    <artifactId>mp-common-swagger</artifactId>
    <version>${project.version}</version>
</dependency>
```

---

## 相关文档

- [mp-common-core 详细文档](./mp-common-core/README.md)
- [工具类参考](../docs/guide/utils-reference.md)
- [注解参考](../docs/guide/annotations.md)
- [AOP 切面](../docs/guide/aop-aspects.md)