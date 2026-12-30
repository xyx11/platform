# Phase 3：维修工单垂直样板

日期：2026-11-28
目标：v1 第一个可演示、可授权的端到端业务场景——设备维修工单。

## 1. 业务链路

`报修 → 派工 → 开始维修 → 提交验收 → 验收完成`，取消作为旁路状态。

状态：`0 待派工 / 1 已派工 / 2 维修中 / 3 待验收 / 4 已完成 / 5 已取消`。

当前用显式状态机实现，后续可替换为 Flowable 流程；先保证业务闭环可跑、可测、可授权。

## 2. 后端

新增 `mp-system/src/main/java/com/micro/platform/system/workorder/`：

- `MaintWorkOrder` 实体、`MaintWorkOrderMapper`；
- `MaintWorkOrderService` / `Impl`：分页、创建、派工、开始、提交、验收、取消、统计；
- `MaintWorkOrderController`：`/system/workorder/**`，每个动作都有 `@SaCheckPermission`。

迁移：

- `V5__workorder.sql`：`maint_work_order` 表 + 菜单/按钮权限 + 两个角色：
  - `maintenance_manager`（维修主管）：报修、派工、开始、提交、验收、取消、查询；
  - `technician`（维修工程师）：查询、开始、提交。
- `V6__drop_command_module.sql`：删除 `sys_command_log` 表与 command 菜单（command 模块已在 Phase 2 归档）。
- `V7__drop_tenant_module.sql`：删除租户/租户套餐表与菜单，租户模块归档到 `attic/phase3-tenant-module/`。
- `V8__drop_job_module.sql`：删除 `sys_job`/`sys_job_log`；`mp-job`、`mp-generator` 归档到 `attic/phase4-modules/`。

## 3. 前端

- [workorder/index.vue](mp-vue/src/views/system/workorder/index.vue)：列表、搜索、状态统计、报修、派工、开始、提交验收、验收、取消。
- [workorder.js](mp-vue/src/api/system/workorder.js)：对应 API。
- 路由 `/system/workorder`，侧边栏增加“维修工单”。
- 派工弹窗改为维修人下拉选择，数据来自 `/system/workorder/assignees`（仅 `workorder:assign` 可访问）。
- 登录后调用 `/auth/me`，把角色/权限存到 `user_permissions` / `user_roles`；工单按钮按 `workorder:*` 权限显示（后端仍强制校验）。

## 4. 验证结果（隔离库，已清理）

| 步骤 | 结果 |
|---|---|
| 空库启动 | ✅ Flyway V1–V6，`Started SystemApplication` |
| `/auth/me` | ✅ admin: roles=["admin"], permissions=["*"] |
| admin 报修 | ✅ 200，生成 `WO...` 工单号 |
| admin 派工给 technician | ✅ 200 |
| technician `/auth/me` | ✅ 仅 workorder:query/start/submit |
| technician 再次派工 | ✅ 403（无 `workorder:assign`） |
| technician 打开派工人员接口 | ✅ 403 |
| technician 开始维修 | ✅ 200 |
| technician 提交验收 | ✅ 200 |
| admin 验收 | ✅ 200 |
| 统计 | ✅ total=1, completed=1 |
| `/system/command/**` | ✅ 404 |
| `/actuator/health` | ✅ HTTP 200 `{"status":"UP"}`（已关闭 mail health） |

## 5. 仍待处理

1. **Flowable 接入**：v1 已明确保留显式状态机，见 [ADR 0002](adr/0002-v1-workorder-state-machine.md)；v0.2 再评估接入。
2. **人员匹配**：派工已支持用户下拉；仍缺少技能/班组/可用性过滤。
3. **前端权限统一**：工单页、用户页、角色页已接入 `v-permission`；其余页面继续推进。
4. **mp-job / mp-generator**：已归档，根 reactor 只剩 `mp-common` + `mp-system`。
5. **集成测试**：已有 `StpInterfaceImplTest`，但仍缺登录/迁移/工单流转的 Spring 集成测试。
6. **HTTP 401 语义与前端刷新**：仍未对齐。
7. **Linux/MySQL 8 与 Docker 回归**：本机验证通过，CI/容器未跑完整链路。

## 6. 下一步

1. v1 工单保留状态机（ADR 0002）；v0.2 评估 Flowable。
2. 把权限隐藏/路由/菜单统一到其他页面，补技能/班组过滤。
3. 收敛剩余页面权限；mp-job/mp-generator 已归档。
4. 补登录、越权、Flyway、工单流转集成测试。
5. 打 v0.1 内部试用包，见 [RELEASE-v0.1](RELEASE-v0.1.md)。
