# Phase 2：真实 RBAC 与安全收敛

日期：2026-11-28
目标：把“登录校验”升级为“接口级授权”，并移除已经确认的危险/无效面。

## 1. 真实 RBAC 落地

- 新增 [StpInterfaceImpl.java](mp-system/src/main/java/com/micro/platform/system/config/StpInterfaceImpl.java)：
  - 从 `sys_user_role -> sys_role -> sys_role_menu -> sys_menu.permission` 加载权限；
  - `admin` 角色返回通配权限 `*`；
  - 角色编码通过新增的 `SysUserMapper.selectRoleCodesByUserId` 查询。
- 242 处 `@PreAuthorize(...)` / `@PreAuthorize("@ss.hasPermission(...)")` 全部替换为 `@SaCheckPermission(...)`（仅 `mp-system`）。
- `SaInterceptor` 默认开启注解校验（`isAnnotation=true`），因此 `@SaCheckPermission` 在进入 controller 前生效。
- `mp-job` / `mp-generator` 仍保留旧注解，不在 v1 单体范围内。

验证（隔离库，已清理）：

| 场景 | 结果 |
|---|---|
| admin 访问 `/system/user/list` | 200 |
| viewer（无角色）访问 | 403 |
| viewer 加上 `system:user:query` 权限后 | 200 |
| 移除 viewer 角色后再次访问 | 403（同一 token 立即生效） |
| 未登录访问 | 401（HTTP 200 + body code 401，见下） |

## 2. 收敛安全白名单

`SecurityConfig` 不再放行：

- `/system/index/**`（Dashboard 统计）
- `/system/todo/stats`
- `/actuator/**` 全部

仅保留：

- `/actuator/health`（健康检查，不返回 details）
- `/auth/**`、Swagger、错误页、静态资源、WebSocket

Actuator 暴露收敛为仅 `health`；`/actuator/prometheus`、`/actuator/info` 已不暴露（请求会被登录拦截）。
移除 `mp-gateway` 与 `mp-system` 的 Nacos 依赖后，空库启动仍通过：4 个 Flyway 迁移 → `Started SystemApplication`（约 9s）→ 登录 200 → 用户列表 200。

## 3. 移除无效租户插件

`MybatisPlusConfig` 不再挂载 `TenantLineInnerInterceptor`。v1 是私有化单租户，避免对没有 `tenant_id` 的表拼接租户条件。`TenantContext`/租户管理接口仍在代码中，待后续整体清理。

## 4. 移除 command 模块

- 控制器、service、entity、mapper、前端页面/API、路由、菜单入口全部归档到 [attic/phase2-command-module](attic/phase2-command-module/README.md)。
- `sys_command_log` 表暂时保留在 V1 中（已有库兼容），后续用迁移删除。
- `/system/command/**` 现在返回 404，不再有命令执行/记录入口。

## 5. 仍待处理

1. **HTTP 状态与前端刷新**：未登录返回 HTTP 200 + body 401，前端依赖 body code 做刷新；改成标准 401 需要同步改 axios 刷新逻辑。
2. **非管理员权限种子**：目前只有 admin 通配；真实角色的菜单/权限需要按 v1 垂直场景补齐。
3. **网关/Nacos**：`mp-gateway` 已归档到 `attic/phase2-gateway-module/`，`mp-system` 已移除 Nacos 依赖与配置；`mp-job`/`mp-generator` 仍是独立模块，未来要么合并、要么明确不随 v1 交付。
4. **租户代码**：`SysTenantController`/`TenantContext` 等仍在，单租户下应删除或明确只读。
5. **command 表/菜单数据**：现有库的 `sys_command_log` 与菜单记录仍在。
6. **Flyway 集成测试**：仍无 Testcontainers 覆盖迁移/登录/越权。
7. **Linux 回归**：Flyway 的 V1/V3/V4 来自本机 MySQL；需在 Linux + MySQL 8 上验证表名大小写与 Flowable 版本。

## 6. 下一步

1. 用维修工单场景补真实菜单、角色、权限种子。
2. 移除网关/Nacos/租户残留，完成单进程部署闭环。
3. 前端 401 刷新与登录态处理对齐 HTTP 语义。
4. 加登录/越权/Flyway 的集成测试。
5. 打 v0.1 内部试用包。
