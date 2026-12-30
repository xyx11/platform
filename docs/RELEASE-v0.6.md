# v0.6 内部试用基线

日期：2026-11-28
主题：消息生命周期、通知模板与邮件出箱重试

## 包含

- 站内信过期时间与每日清理；消息中心显示过期时间，管理员可手动清理。
- 通知模板（`sys_notification_template`）：工单派工/提交验收/验收文案可配置，支持站内信与邮件渠道。
- 邮件出箱（`sys_notification_outbox`）：失败退避重试、单条重试、立即调度、管理页面。
- 工单通知改为模板渲染；WebSocket、站内信、邮件三通道解耦，通知失败不影响工单事务。
- V12 迁移：`sys_message.expire_time`、模板表、出箱表、菜单与权限。
- 新增 `SchedulingConfig`；旧待办邮件提醒默认关闭。
- 消息中心：过期时间列与“清理过期”入口。

## 不包含

- 短信渠道、模板预览/测试发送、分布式调度锁。
- 真实 SMTP 端到端测试（集成测试使用 FakeEmailSender）。
- 数据权限、SSO、SaaS。
- systemd/离线安装器、License。

## 验证

- `mvn -B test`（Docker/MySQL8/Redis）：37 tests / 0 failures / 0 skipped。
- 工单派工：站内信标题来自模板；邮件出箱 PENDING → SENT。
- 失败重试：retry_count=1、退避后再次发送成功。
- 过期消息：列表/未读数过滤；清理任务逻辑删除。
- 模板 CRUD、内置模板删除保护通过。
- 前端 `npm run build` 通过。
- v0.6 镜像在容器内冒烟通过：健康检查、匿名 401、验证码登录、通知模板 3 条、工单创建/派工、模板渲染站内信与过期时间、标记已读、手动清理、邮件关闭时调度拦截。

## 升级

1. 备份数据库。
2. 替换 jar 与前端 dist；启动时 Flyway 自动执行 V12。
3. 邮件默认关闭；如需启用，配置 `spring.mail.*` 并设置：

```yaml
notification:
  email:
    enabled: true
```

4. 站内信默认保留 90 天；可通过 `notification.message.retention-days` 调整，调整后可在消息中心手动清理一次。
5. 旧库中已有消息 `expire_time` 为空，不会被保留期清理；需要时由管理员手动清理或后续补数据。

## 已知限制

- 邮件出箱为单实例调度；多实例部署前需增加分布式锁。
- 占位 SMTP 配置仍存在，但 `notification.email.enabled=false` 时不会外连。
- 模板变量缺失时渲染为空串，编辑页面需按提示填写。
