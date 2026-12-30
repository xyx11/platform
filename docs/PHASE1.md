# Phase 1：合并认证 + Flyway 基线

> **后续更新**：Phase 2 已归档 `mp-gateway`、移除 `mp-system` 的 Nacos 依赖，并完成真实 RBAC；以 [Phase 2](PHASE2.md) 为准。

日期：2026-11-28
目标：把 v1 从“5 个服务”收敛到“1 个模块化单体宿主”，并把数据库从手工 `schema.sql` 迁移到 Flyway。

## 1. 认证合并进 mp-system

- `mp-auth` 的 `AuthController`、`AuthService`、登录 DTO 已移动到：
  - `mp-system/src/main/java/com/micro/platform/auth/controller/AuthController.java`
  - `mp-system/src/main/java/com/micro/platform/auth/service/AuthService.java`
  - `mp-system/src/main/java/com/micro/platform/auth/dto/*`
- 认证复用 `mp-system` 的 `SysUser`、`SysLoginLog`、`SysUserMapper`、`SysLoginLogMapper`，不再复制实体/Mapper。
- `mp-auth` 剩余模块、旧配置、Dockerfile 归档到 `attic/phase1-auth-module/`，不再参与 Maven 构建。
- 根 `pom.xml` 移除 `mp-auth` 模块；`mp-system` 增加 `easy-captcha` 依赖。
- 端点路径保持 `/auth/**`，`mp-system` 的 Sa-Token 拦截器原本就放行 `/auth/**`。

## 2. Flyway 基线

迁移文件位于 `mp-system/src/main/resources/db/migration/`：

| 版本 | 内容 |
|---|---|
| `V1__baseline.sql` | 33 张业务表（sys_*、form_*、workflow/wf 等），从当前库导出，DDL-only |
| `V2__seed_admin.sql` | admin/admin123（BCrypt）、admin 角色、用户角色映射 |
| `V3__flowable_schema.sql` | 70 张 Flowable 7 表（ACT_*/FLW_*），`CREATE TABLE IF NOT EXISTS` |
| `V4__flowable_properties.sql` | Flowable `schema.version` 等属性，`INSERT IGNORE` |

配置（`application.yml`）：

```yaml
spring:
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
    baseline-version: 1
```

- **全新库**：V1 → V2 → V3 → V4 全部执行。
- **已有库**：Flyway 以 V1 为 baseline，跳过 V1，执行 V2/V3/V4；V3/V4 可重复执行，不会破坏已有表。
- Flowable 的 `database-schema-update` 设为 `false`，由 V3/V4 管理表与版本属性。

> 注意：V1/V3/V4 是从作者本机现有库导出的。正式发版前需要在 Linux/MySQL 8 上跑一次全新安装回归，并确认 Flowable 表名大小写（`lower_case_table_names=0`）。

## 3. 验证结果

本机 MySQL + Redis，隔离库 `micro_platform_flyway_smoke`（已清理）：

- 空库启动 `mp-system`：Flyway 依次应用 V1/V2/V3/V4，`Successfully applied 4 migrations`。
- `SystemApplication` 启动成功（约 9s）。
- `/auth/captcha` → 从 Redis 取验证码 → `admin/admin123` 登录 → 拿到 token。
- 带 token 调 `/system/user/list` → 200；响应不再包含 `password`。
- 不再需要单独启动 `mp-auth`；认证与业务在同一个进程内。
- 已有库升级路径：克隆现有 `micro_platform` → Flyway 以 V1 为 baseline（跳过 V1）→ 执行 V2/V3/V4 → 应用启动成功。
- `docker compose config` 校验通过；compose 已改为单进程 + MySQL + Redis，不再依赖 Nacos/auth/gateway。受本机 Docker daemon 未启动限制，未执行镜像构建/容器联调。

## 4. 仍未解决

1. **真实 RBAC 未接通**：`@PreAuthorize` 仍无 `@EnableMethodSecurity`；没有 `StpInterface`；权限/菜单仍只在前端。
2. **网关/Nacos 仍在**：v1 目标不需要它们；下一步移除或标记 deprecated。
3. **伪多租户**：核心表无 `tenant_id`，`TenantContext` 设置后不清理；按 v1 单租户移除。
4. **命令模块**：`/system/command/execute` 已删，但 command 的只读列表/菜单/表仍在，下一步整体移除。
5. **compose/k8s**：compose 已按单体重写并通过语法校验，但未在 Docker 中实际构建/启动；`Dockerfile.auth` 已归档。
6. **测试**：Flyway 迁移没有集成测试（Testcontainers）；当前 7 个 Mockito 单测不覆盖启动/迁移。
7. **前端联调**：`/api/auth` 已改指向 8082；compose 内用 `VITE_PROXY_TARGET=http://system:8082`。Vite 仍是 dev server，生产需要 nginx 静态托管。
8. **schema.sql 遗留**：保留作参考，不再作为安装入口；后续删除或标注 deprecated。
9. **前端 v2 路由仍在**：`/system/data-permission/{rule,config,test}` 页面仍可访问，但后端 data-permission v2 已停放到 `attic/`；访问会报错，Phase 2 一并移除或重做。

## 5. 下一步

1. 实现 `StpInterface`（复用 `SysUserMapper.selectPermissionsByUserId`），开启真实权限校验，默认拒绝。
2. 移除网关/Nacos 依赖，补单进程部署脚本与 compose。
3. 删除 command 模块与伪多租户。
4. 在 Linux + MySQL 8 上做全新安装/升级回归。
5. 维修工单 2–3 条端到端模板。
