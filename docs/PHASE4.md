# Phase 4：v0.1 单进程收敛与验证

日期：2026-11-28

## 1. 模块范围

根 Maven reactor 只剩：

- `mp-common`（common-core/redis/security/log/swagger）
- `mp-system`（认证 + 系统 + 工作流 + 表单 + 维修工单）

已归档：

- `mp-auth`（合并进 mp-system）
- `mp-gateway`
- `mp-job`、`mp-generator`
- 前端 job/generator 页面、路由、菜单
- tenant、command、data-permission v2 半成品（此前）

## 2. 本轮新增

- `V8__drop_job_module.sql`：删除 `sys_job`/`sys_job_log`。
- 前端 `v-permission` 指令，已接入工单、用户、角色页面。
- 侧边栏菜单按权限过滤；工单路由增加 `workorder:query` 守卫。
- `/auth/me` 返回角色/权限；登录后写入 localStorage。
- 工单派工使用维修人下拉。
- `SecurityUtil.getUserId()` 在无 Sa-Token 上下文时返回 null（异步/测试安全）。
- 真实 refresh token：登录写入 Redis（7 天），`/auth/refresh` 轮换；前端保存并在刷新时更新。
- 刷新失败返回 body 401；未登录业务响应仍是 HTTP 200 + body 401。
- Testcontainers Flyway 集成测试（MySQL 8，失败自动清理；Ryuk 在 surefire 中关闭以适配受限网络）。
- v0.1 打包脚本与安装文档。

## 3. 验证

| 检查 | 结果 |
|---|---|
| `mvn -B clean verify` | ✅ 29 tests / 0 failures / 0 skipped |
| Testcontainers Flyway（MySQL 8） | ✅ V1–V8 应用，command/tenant/job 表已移除 |
| 前端 `npm run build` | ✅ built |
| `npm ci` | ✅ 同步 |
| `docker compose config` | ✅ 通过 |
| v0.1 打包 | ✅ dist/micro-platform-v0.1.tar.gz |

Docker 镜像构建未完成：本机 Docker Hub 网络不可达（拉取 `eclipse-temurin:17-jre` 超时），但 Docker daemon 可用，Testcontainers 已用本地 `mysql:8.0` 完成迁移验证。`Dockerfile.system`/compose 已支持 `BASE_IMAGE` 覆盖，便于使用镜像代理或离线基础镜像。

## 4. 仍待处理

1. 其余页面按钮权限接入：用户/角色/工单/部门/菜单/字典/通知已完成；菜单与工单路由已过滤。
2. Docker 镜像构建与 compose 一键启动（需可访问的镜像仓库/代理）。
3. Linux + MySQL 8 的完整安装/升级回归（Testcontainers 已覆盖迁移，未覆盖前端/Nginx）。
4. 未登录业务响应改为标准 HTTP 401（刷新链路已支持）。
5. `sys_data_permission` 等历史表/功能的产品取舍。
6. Flowable 工单流程（v0.2，ADR 0002）。

## 5. 下一步

1. 统一剩余页面权限与菜单过滤。
2. 提供可离线使用的镜像构建方案（本地基础镜像/镜像包）。
3. 补登录/工单 API 的 Spring 集成测试。
4. 开始 v0.2：Flowable 工单、SSO、备份/升级器。
