# Phase 5：v0.1 RC 硬化

日期：2026-11-28

## 1. HTTP 401 语义

- `GlobalExceptionHandler.handleNotLoginException` 改为 `@ResponseStatus(401)`；未登录业务接口现在返回 HTTP 401 + body `{code:401}`。
- 前端 `request.js` 统一 401 刷新：
  - 成功响应的 body 401 与 HTTP 401 错误走同一处理；
  - 并发 401 复用同一个 refresh Promise；
  - `/auth/login`、`/auth/refresh` 不触发刷新；
  - 每个请求只重试一次；
  - 刷新失败清 `access_token/refresh_token/user_info/user_permissions/user_roles` 并回登录。
- 退出登录清理 refresh token 与权限。

验证：

- 集成测试 `anonymousRequestReturns401` 通过（HTTP 401）。
- 登录 → `/auth/me` → 用户列表 → 工单全流程 → refresh 轮换通过。

## 2. 真实 HTTP 集成测试

新增 `AuthWorkOrderApiTest`（Testcontainers MySQL 8 + Redis）：

- 验证码 → admin 登录 → RBAC → 用户列表；
- 报修 → 派工 → 开始 → 提交 → 验收 → 统计；
- refresh token 轮换，旧 token 失效；
- 匿名请求 401。

Docker 可用时执行；无 Docker 自动跳过。CI Ubuntu + Docker 会跑。

## 3. 移除未生效的历史数据权限

- 归档 `SysDataPermission*`、`DataScope*`（注解/aspect/context/enum/interceptor/mapper/service/util）、`SysDataPermissionServiceTest` 与前端 data-permission 页面/路由到 `attic/phase5-data-permission/`。
- `V9__drop_data_permission.sql` 删除 `sys_data_permission` 表与相关菜单。
- 原因：该实现没有接入真实 SQL 过滤，保留会误导“有行级权限”。v0.2 再基于 RBAC + 注册的 MyBatis 拦截器重做。

## 4. 离线镜像

- 新增 `scripts/build-image-offline.sh`：接收 JRE 17 基础镜像 tar，`docker load` → `docker build --build-arg BASE_IMAGE` → `docker save`。
- `docs/INSTALL.md` 增加离线构建步骤。
- Docker Hub 不可达时仍可交付镜像 tar 路径；实际构建需要基础镜像 tar。
- 已用 Ubuntu 24.04 rootfs + Temurin JRE + fontconfig/DejaVu 构建基础镜像 tar，`build-image-offline.sh` 成功产出 `micro-platform/system:v0.1`，容器内 health UP、验证码、登录、工单、匿名 401 全部通过。
- 验证码依赖 AWT 字体；基础镜像必须包含 `fontconfig` 和 DejaVu 字体，文档已注明。

## 5. 验证

| 检查 | 结果 |
|---|---|
| `mvn -B test`（Docker 可用） | ✅ 26 tests / 0 failures / 0 skipped |
| Testcontainers MySQL 8 + Redis API 测试 | ✅ 通过 |
| Flyway V1–V9 | ✅ 通过，`sys_data_permission` 已删除 |
| `npm run build` | ✅ built |
| 前端 401 刷新 | ✅ 集成测试覆盖后端；前端构建通过 |
| v0.1 打包 | ✅ 已重建（约 103MB） |

## 6. 仍待处理

1. Docker 镜像已用离线基础镜像验证；正式发布需固定/维护该基础镜像来源。
2. Linux + MySQL 8 完整运行回归：API 集成测试在 Docker/MySQL8 已覆盖登录/工单，CI 需跑一次 Ubuntu。
3. Flowable 工单流程（v0.2，ADR 0002）。
4. 菜单/路由权限已覆盖核心页，仍需补剩余页面按钮。
5. `sys_role.data_scope` 字段保留，但 v1 无数据权限实现；v0.2 重新设计。

## 7. 下一步

1. 用离线基础镜像构建并跑 compose。
2. 在 CI 上确认 Testcontainers 任务（Ubuntu Docker）。
3. 开始 v0.2：Flowable、数据权限重做、SSO。
