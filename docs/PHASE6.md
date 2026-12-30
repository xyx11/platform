# Phase 6：Flowable 驱动的维修工单

日期：2026-11-28

## 1. 流程

新增 `processes/maint-work-order.bpmn20.xml`，process key `maintWorkOrder`：

```
start -> assignTask(派工/维护主管) -> repairTask(维修/工程师) -> acceptTask(验收/维护主管) -> end
```

- `assignTask` / `acceptTask`：`candidateGroups=maintenance_manager`
- `repairTask`：`candidateGroups=technician`，派工后设置具体 assignee
- Flowable Spring Boot 自动部署 `processes/` 下的 BPMN（启动日志可见）。

## 2. 工单双路径

- 新工单：保存业务表后启动 Flowable 流程，写入 `process_instance_id`。
- 派工：完成 `assignTask`，把 `repairTask` 指派给维修人，状态 1。
- 开始维修：状态 1 → 2，不完成 Flowable 任务。
- 提交验收：校验 assignee，完成 `repairTask`，状态 3。
- 验收：完成 `acceptTask`，流程结束，状态 4。
- 取消：删除运行中流程实例，状态 5。
- `process_instance_id` 为空的旧工单继续走原状态机，不强制迁移。

## 3. 权限

- `workorder:assign/accept`：维护主管。
- `workorder:start/submit`：维修人；服务层校验 assignee（admin 例外）。
- 任务不存在/已推进返回 409 “流程状态已变化”。
- Flowable 与业务表同事务。

## 4. 迁移

`V10__workorder_process.sql`：

```sql
ALTER TABLE maint_work_order
  ADD COLUMN process_instance_id varchar(64) NULL,
  ADD INDEX idx_workorder_process (process_instance_id);
```

已有库 baseline 后执行 V10；旧工单列值为空。

## 5. 验证

| 检查 | 结果 |
|---|---|
| `mvn -B test`（Docker） | ✅ 28 tests / 0 failures / 0 skipped |
| 创建工单 | ✅ 返回 processInstanceId |
| 派工/开始/提交/验收 | ✅ Flowable 任务推进 + 状态一致 |
| 验收/取消后流程实例 | ✅ 已结束 |
| 旧状态机工单 | ✅ 单测兼容 |
| `V1–V10` | ✅ MySQL 8 Testcontainers 通过 |
| 前端构建 | ✅ |
| v0.2 镜像 | ✅ 离线构建 + 容器内验证（health/验证码/登录/工单全流程/匿名 401） |

## 6. 仍待处理

1. 会签/加签/流程版本 UI。
2. 历史工单批量流程迁移（当前不做）。
3. 数据权限重做、SSO、SaaS。
4. 基础镜像来源与 CI Docker 实跑。

## 7. 发布

- `scripts/package.sh v0.2` 产出 `dist/micro-platform-v0.2.tar.gz`。
- `scripts/build-image-offline.sh v0.2` 产出 `dist/micro-platform-system-v0.2.tar`（已在容器内验证）。
- compose 端口支持 `MYSQL_PORT`/`REDIS_PORT`/`SYSTEM_PORT` 覆盖。
