# MP Auth - 认证授权服务

`mp-auth` 模块提供系统的认证授权功能，负责用户登录、Token 管理和权限验证。

## 目录结构

```
mp-auth/
├── src/main/java/com/micro/platform/auth/
│   ├── controller/      # 控制器
│   │   └── LoginController.java
│   ├── service/         # 服务层
│   │   ├── LoginService.java
│   │   └── SysPermissionService.java
│   ├── entity/          # 实体类
│   │   └── LoginBody.java
│   └── AuthApplication.java
└── src/main/resources/
    ├── application.yml  # 配置文件
    └── banner.txt       # 启动 Banner
```

## 功能特性

### 1. 用户登录

支持多种登录方式：
- 账号密码登录
- 手机号验证码登录 (可扩展)
- 第三方登录 (可扩展)

**登录接口**:
```http
POST /auth/login
```

**请求体**:
```json
{
  "username": "admin",
  "password": "admin123",
  "code": "",
  "uuid": ""
}
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "userInfo": {
      "userId": 1,
      "userName": "admin",
      "roles": ["admin"],
      "permissions": ["*:*:*"]
    }
  }
}
```

---

### 2. Token 管理

- 基于 Sa-Token 框架实现
- 支持 JWT 和 Redis 两种模式
- 支持 Token 续期

**Token 刷新**:
```http
POST /auth/refresh
```

**Token 登出**:
```http
POST /auth/logout
```

---

### 3. 权限验证

- 菜单权限
- 按钮权限
- 数据权限

**权限注解**:
```java
@PreAuthorize("@ss.hasPermission('system:user:list')")
public Result list() {
    return Result.success(userService.list());
}
```

---

## 配置说明

### application.yml

```yaml
sa-token:
  # token 名称
  token-name: Authorization
  # token 有效期 (秒)
  timeout: 86400
  # 是否允许同一账号并发登录
  is-concurrent: true
  # token 风格 (uuid | simple-uuid | random-uuid | tik | uuid-64)
  token-style: uuid
  # 是否输出操作日志
  is-log: true
  # 是否从 header 读取 token
  is-read-header: true
  # 是否从 cookie 读取 token
  is-read-cookie: false
```

---

## 安全配置

### 密码加密

使用 BCrypt 强哈希加密：
```java
String encodedPassword = BCrypt.hashpw(rawPassword, BCrypt.gensalt());
boolean matches = BCrypt.checkpw(rawPassword, encodedPassword);
```

### 登录日志

记录每次登录信息：
- 登录时间
- 登录 IP
- 登录地点
- 浏览器信息
- 操作系统

---

## 集成方式

### 1. Maven 依赖

```xml
<dependency>
    <groupId>com.micro.platform</groupId>
    <artifactId>mp-common-security</artifactId>
    <version>${project.version}</version>
</dependency>
```

### 2. 主启动类

```java
@SpringBootApplication
@EnableDiscoveryClient
public class AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
```

---

## 服务调用

### Feign 客户端

```java
@FeignClient(name = "mp-auth", path = "/auth")
public interface AuthClient {

    @PostMapping("/internal/validate")
    Result<UserInfo> validateToken(@RequestBody TokenValidateDTO dto);

    @GetMapping("/internal/user/{userId}")
    Result<UserDTO> getUserById(@PathVariable Long userId);
}
```

---

## 常见问题

### 1. Token 失效

检查以下配置：
- `sa-token.timeout` 是否设置正确
- Redis 服务是否正常
- 系统时间是否同步

### 2. 权限验证失败

- 检查用户是否分配了角色
- 检查角色是否分配了权限
- 检查权限标识是否正确

---

## 相关文档

- [API 文档](../../docs/api/auth.md)
- [权限配置指南](../../docs/guide/system/role.md)
- [Sa-Token 官方文档](https://sa-token.cc/)