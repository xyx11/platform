# Phase 10：消息生命周期与通知生产化

日期：2026-11-28

## 1. 站内消息生命周期

- V12 给 `sys_message` 增加 `expire_time` 与索引。
- 发送消息时默认写入“当前时间 + 保留天数”（`notification.message.retention-days`，默认 90 天）。
- “我的消息”列表与未读数过滤已过期消息。
- 新增每日 03:30 清理任务：逻辑删除超过保留期或已过期的消息；`notification.message.cleanup-enabled=false` 可关闭。
- 新增 `POST /system/message/cleanup?days=`，管理员可手动清理；消息中心页面提供“清理过期”入口。

## 2. 通知模板

新增 `sys_notification_template`：

- `template_code` 唯一，内置 `WORKORDER_ASSIGN`、`WORKORDER_SUBMIT`、`WORKORDER_ACCEPT`；
- 标题/内容支持 `${var}` 占位符，只做字符串替换，不做表达式求值；
- 渠道支持 `INAPP`、`EMAIL`；内置模板可停用、不可删除；
- 管理端新增“通知模板”页面与 CRUD 接口，权限 `system:notification:template:*`；
- 工单派工/提交验收/验收改为模板渲染，模板缺失时使用代码兜底文案。

## 3. 邮件出箱

新增 `sys_notification_outbox`：

- 业务事务内只写 PENDING，不直接连接 SMTP；
- 调度器按 `PENDING` 且 `next_retry_time <= 当前时间` 认领，条件更新防止重复发送；
- 失败按 1/5/15/60/240 分钟退避，达到 `notification.email.max-retry` 后置 FAILED；
- `SENDING` 超过 10 分钟视为异常并重新认领；
- 邮件默认关闭，必须配置真实 SMTP 后设置 `notification.email.enabled=true`；
- 新增“邮件队列”页面，支持列表、单条重试、立即调度，权限 `system:notification:outbox:*`。

调度通过新增的 `SchedulingConfig` 启用；旧待办邮件提醒任务改为 `notification.todo-reminder.enabled=true` 才注册，避免占位 SMTP 触发外连。

## 4. 验证

| 检查 | 结果 |
|---|---|
| `mvn -B test`（Docker/MySQL8/Redis） | ✅ 37 tests / 0 failures / 0 skipped |
| `V1–V12` Flyway | ✅ MySQL 8 通过，`sys_message.expire_time`/模板/出箱表存在 |
| 工单派工模板渲染 + 站内信 | ✅ 标题来自 `WORKORDER_ASSIGN` |
| 邮件出箱落库与发送 | ✅ PENDING → SENT |
| 失败退避后重试成功 | ✅ retry_count=1 后恢复 PENDING，再次发送 SENT |
| 过期消息过滤 | ✅ 列表与未读数均不包含 |
| 过期/超期清理 | ✅ 逻辑删除，保留有效消息 |
| 模板 CRUD / 内置删除保护 | ✅ |
| 前端 `npm run build` | ✅ |
| v0.6 容器冒烟 | ✅ 见发布说明 |

## 5. 仍待处理

1. 短信网关接入（当前仅邮件出箱，`channels` 预留但校验不允许 SMS）。
2. 模板预览与“发送测试邮件”；当前只能通过工单或出箱页面验证。
3. 多实例部署的分布式调度锁；当前依赖数据库条件更新，单实例场景足够。
4. 真实 SMTP 端到端验证（集成测试使用 FakeEmailSender，避免外连）。
5. CI Ubuntu + Docker 实跑。

## 6. 发布

- `scripts/package.sh v0.6` → `dist/micro-platform-v0.6.tar.gz`
- `scripts/build-image-offline.sh v0.6` → `dist/micro-platform-system-v0.6.tar`
- 新增配置项与升级说明见 [INSTALL](INSTALL.md)、[RELEASE-v0.6](RELEASE-v0.6.md)。
