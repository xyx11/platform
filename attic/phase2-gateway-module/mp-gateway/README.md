# MP Gateway - 网关服务

`mp-gateway` 模块基于 Spring Cloud Gateway。**v1 私有化单租户不使用网关**（认证已合并进 `mp-system`），本模块保留作未来拆分参考，当前不是部署入口。

## 目录结构

```
mp-gateway/
├── src/main/java/com/micro/platform/gateway/
│   ├── config/
│   │   ├── GatewayConfig.java         # 网关配置
│   │   ├── CorsConfig.java            # 跨域配置
│   │   └── SwaggerProvider.java       # Swagger 聚合
│   ├── filter/
│   │   ├── AuthFilter.java            # 认证过滤器
│   │   ├── RateLimitFilter.java       # 限流过滤器
│   │   └── LogFilter.java             # 日志过滤器
│   └── GatewayApplication.java
└── src/main/resources/
    ├── application.yml                # 配置文件
    └── bootstrap.yml                  # Bootstrap 配置
```

## 功能特性

### 1. 路由转发

基于 Spring Cloud Gateway 的路由配置，支持动态路由。

**配置示例**:

```yaml
spring:
  cloud:
    gateway:
      routes:
        # 认证服务
        - id: mp-auth
          uri: lb://mp-auth
          predicates:
            - Path=/auth/**
          filters:
            - StripPrefix=0

        # 系统服务
        - id: mp-system
          uri: lb://mp-system
          predicates:
            - Path=/system/**
          filters:
            - StripPrefix=0

        # 生成器服务
        - id: mp-generator
          uri: lb://mp-generator
          predicates:
            - Path=/generator/**
          filters:
            - StripPrefix=0
```

---

### 2. 认证鉴权

全局过滤器验证 Token，拦截未授权的请求。

```java
@Component
public class AuthFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String token = exchange.getRequest().getHeaders().getFirst("Authorization");

        // 验证 Token
        if (!SaTokenUtil.isValid(token)) {
            return Mono.error(new NotLoginException());
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
```

---

### 3. 限流控制

基于 Redis 的限流算法，支持按 IP、用户、接口限流。

**配置示例**:

```yaml
spring:
  cloud:
    gateway:
      filter:
        request-rate-limiter:
          redis-rate-limiter:
            replenishRate: 10  # 令牌补充速率
            burstCapacity: 20  # 令牌桶容量
```

---

### 4. 跨域配置

全局 CORS 配置，支持跨域请求。

```java
@Configuration
public class CorsConfig {

    @Bean
    public CorsWebFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOrigin("*");
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsWebFilter(source);
    }
}
```

---

### 5. 日志记录

记录请求日志，包括请求时间、IP、耗时等。

```java
@Component
public class LogFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startTime = System.currentTimeMillis();

        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            long耗时 = System.currentTimeMillis() - startTime;
            log.info("请求耗时：{}ms", 耗时);
        }));
    }
}
```

---

### 6. Swagger 聚合

聚合各微服务的 Swagger 文档。

```java
@Component
public class SwaggerProvider {

    @Autowired
    private DiscoveryClient discoveryClient;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
            .route("service-swagger", r -> r
                .path("/swagger-ui/{service}/**")
                .uri(uriBuilder -> {
                    String serviceId = uriBuilder.getQueryParams().getFirst("service");
                    return URI.create("lb://" + serviceId);
                }))
            .build();
    }
}
```

---

## 配置说明

### application.yml

```yaml
server:
  port: 8080

spring:
  application:
    name: mp-gateway

  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848

    gateway:
      discovery:
        locator:
          enabled: true
          lower-case-service-id: true

      routes:
        - id: mp-auth
          uri: lb://mp-auth
          predicates:
            - Path=/auth/**

        - id: mp-system
          uri: lb://mp-system
          predicates:
            - Path=/system/**

  data:
    redis:
      host: localhost
      port: 6379
```

---

## 过滤器执行顺序

| 过滤器 | 顺序 | 说明 |
|--------|------|------|
| AuthFilter | -100 | 认证过滤 |
| RateLimitFilter | -50 | 限流过滤 |
| LogFilter | 100 | 日志记录 |

---

## 错误处理

### 全局异常处理

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotLoginException.class)
    public Result handleNotLogin(NotLoginException e) {
        return Result.error(401, "未登录或 Token 已过期");
    }

    @ExceptionHandler(NotPermissionException.class)
    public Result handleNotPermission(NotPermissionException e) {
        return Result.error(403, "无权限访问");
    }
}
```

---

## 常见问题

### 1. 路由 404

检查以下配置：
- 路由配置是否正确
- 服务是否注册到 Nacos
- StripPrefix 配置是否正确

### 2. Token 验证失败

- 检查认证服务是否正常
- 检查 Token 格式是否正确
- 检查过滤器执行顺序

---

## 相关文档

- [部署指南](../docs/guide/deploy.md)
- [架构设计](../docs/guide/architecture.md)
- [Spring Cloud Gateway 官方文档](https://spring.io/projects/spring-cloud-gateway)