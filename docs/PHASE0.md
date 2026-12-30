# Phase 0：先让项目成立

日期：2026-11-28
目标：把仓库从“不可构建、不可启动、带 RCE”恢复到**可构建、可启动、可登录**的内部基线，为 v1（私有化单租户 + 垂直流程 + 模块化单体）让路。

## 本阶段做了什么

### 1. 恢复后端构建

- 修复 `mp-system` 的 `RedisConfig`：移除依赖不存在 API 的 `RedisCacheManager`，缓存统一用 Caffeine；RedisTemplate 改用 `GenericJackson2JsonRedisSerializer`。
- 修复 `mp-auth` 的 `GlobalExceptionHandler`：改用统一的 `Result`，删除与 common 模块重名的异常处理器。
- 修复 `mp-auth` 的 `R` 引用（common 模块只有 `Result`）。
- 隔离未完成的 data-permission v2 与重复启动类到 `attic/phase0-2026-11-28/`（未删除，可恢复）。
- 排除 actuator 的 `ManagementWebSecurityAutoConfiguration`，避免“排除 SecurityAutoConfiguration 后 actuator 仍要求 HttpSecurity”导致的启动失败。
- 修复非法 logback pattern（`%40.40c{1.}` / `%4L`），此前会导致日志系统初始化失败。

验证：

```bash
export JAVA_HOME=<JDK 17>
mvn -B clean verify   # BUILD SUCCESS（2026-11-28 09:11）
```

### 2. 修复启动配置与初始账号

- `mp-system/src/main/resources/application.yml` 原本有两个 `spring:` 根键，Spring Boot 3.2.5 会拒绝加载；已合并。
- `schema.sql` 中 admin 的 BCrypt hash 与 `admin123` 不匹配；已替换为真实 hash，并用 `BCryptPasswordEncoder.matches` 验证通过。
- JDK 必须为 17：默认 JDK 24/25 下 Lombok 1.18.32 会先崩溃。新增 `.java-version` 与 README 说明。

### 3. 移除 RCE

- 删除 `SysCommandController` 的 `/system/command/execute`。
- 删除 `SysCommandLogService.executeCommand` 及其 `Runtime.exec("/bin/sh", "-c", ...)` 实现。
- 删除前端命令执行对话框、API 与调用。
- 保留命令执行记录的只读列表/删除，后续可整体移除。

验证：`grep -r "Runtime.getRuntime().exec" mp-*` 仅剩 `ServerMonitorServiceImpl` 的固定只读命令（读取 CPU 型号），不接收用户输入。

### 4. 修复前端构建

- `data-permission-rule/index.vue` 的 `Pagination` 路径改为真实文件。
- `vite.config.js` 合并重复的 `rollupOptions`，去掉错误的 `external`（bpmn-js 必须打包），移除未安装的 terser，改用 esbuild。

验证：`cd mp-vue && npm run build` → `✓ built`。

### 5. 冒烟验证（本机，隔离库）

- 从现有 `micro_platform` 克隆到 `micro_platform_phase0_smoke`，仅用于验证。
- 启动 `mp-system`（18082）与 `mp-auth`（18081），关闭 Nacos。
- 流程：获取验证码 → `admin/admin123` 登录 → 拿到 token → 调用 `/system/user/list` → 200。
- 同时发现并修复：用户列表把 `password` hash 返回给前端；已在 `SysUser.password` 上加 `@JsonProperty(WRITE_ONLY)`，复测响应中不再出现 `password`。
- `/system/command/execute` 已无 POST 映射（返回 405/500，取决于全局异常处理），不再执行 shell。
- 验证用的临时库 `micro_platform_phase0_smoke` 与临时服务已清理；本机 MySQL 恢复到原先的停止状态（Redis 原本就在运行，未改动）。

## 被移出构建的代码

见 `attic/phase0-2026-11-28/README.md`：

- data-permission v2（controller/service/entity/mapper/plugin/DTO/test）
- 自定义 health indicators 与 `HealthController`（与 actuator 重复，且有多个 `HealthIndicator` 注入歧义）
- 重复的 `Application.java`（保留 `SystemApplication`）

## 当前仍存在的风险（Phase 1 处理）

1. **鉴权仍未真正生效**：288 处 `@PreAuthorize` 没有 `@EnableMethodSecurity`；网关没有鉴权过滤器；`/system/index/**`、`/system/todo/stats`、`/actuator/**` 仍在白名单。
2. **多租户仍是装饰**：核心表没有 `tenant_id`，`TenantContext` 设置后不清理。v1 决定走私有化单租户，应移除/停用。
3. **数据库无迁移体系**：`schema.sql` 导入仍有列数不匹配错误；Flowable 表依赖已有库；需要 Flyway baseline。
4. **部署链路不可用**：`docker-compose.yml` 的 `mysql-init` 不存在；Nacos 需要自己的库表；`SPRING_DATASOURCE_*` 与 dynamic-datasource 不匹配。Phase 1 重新做。
5. **仓库卫生**：logs/target/VitePress cache 仍被 Git 跟踪；`.git` 223MB；建议单独做一次历史清理。
6. **微服务形态未收敛**：v1 目标是模块化单体；当前仍是 5 个服务 + Nacos。

## 下一步（Phase 1）

1. 以 `mp-system` 为宿主合并 `mp-auth`，形成单一 `mp-app`。
2. Flyway baseline + 修复 schema 导入错误。
3. 一套鉴权（Sa-Token + 权限提供者），默认拒绝；删除 command 模块。
4. 移除伪多租户，确定私有化部署模型。
5. 维修工单 2–3 条端到端模板。
6. Docker/离线包、安装/升级/备份文档。

## 复现命令

```bash
# 后端
export JAVA_HOME=/path/to/jdk-17
mvn -B clean verify

# 前端
cd mp-vue && npm run build

# 本机冒烟（可选，需要 MySQL/Redis）
# 1) 准备一个隔离库并导入 schema
# 2) 启动 mp-auth / mp-system，覆盖 datasource 与 Nacos 开关
# 3) curl /auth/captcha -> 取 Redis captcha code -> /auth/login -> 带 token 调 /system/user/list
```
