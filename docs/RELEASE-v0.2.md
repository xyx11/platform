# v0.2 内部试用基线

日期：2026-11-28
主题：Flowable 驱动的维修工单

## 包含

- 新增 BPMN `maintWorkOrder`：派工 → 维修 → 验收。
- 新工单启动 Flowable 流程，写入 `process_instance_id`。
- 保留旧工单状态机路径（列值为空）。
- 任务推进与业务状态同事务；取消删除运行中流程。
- V10：`maint_work_order.process_instance_id` + 索引。
- 工单接口/前端不变，响应新增 `processInstanceId`。
- compose 端口可配置：`MYSQL_PORT`/`REDIS_PORT`/`SYSTEM_PORT`。
- 通用打包脚本：`scripts/package.sh <version>`。

## 不包含

- 历史工单批量流程迁移。
- 会签/加签/流程版本 UI。
- 数据权限重做、SSO、SaaS。
- 多租户。

## 升级

1. 备份数据库。
2. 替换 jar；Flyway 自动执行 V10。
3. 已有工单 `process_instance_id` 为空，继续状态机；新工单走 Flowable。
4. 前端无需改动。

## 验证

- 28 tests / 0 failures（Docker/MySQL8/Redis）。
- v0.2 镜像容器内：health UP、验证码、登录、工单 Flowable 全流程、匿名 401 通过。
- 创建/派工/开始/提交/验收/取消/流程结束通过。
- 旧状态机单测通过。

## 已知限制

- Flowable 定义部署在应用启动时；流程变更需发布新版本。
- 没有流程实例对账任务；异常中断需人工核查。
- 数据权限、SSO、备份升级器未包含。
