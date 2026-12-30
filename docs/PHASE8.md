# Phase 8：站内消息中心接入

日期：2026-11-28

## 1. 持久化通知

工单派工/提交验收/验收时，除 WebSocket 推送外，同时写入现有 `sys_message`：

- 派工：通知维修人；
- 提交验收：通知报修人；
- 验收：通知维修人 + 报修人（去重）。
- 消息类型：待办消息（3），级别默认普通。
- 消息发送失败不影响工单状态事务。

## 2. 前端消息中心

`NoticeIcon` 不再调用 `/system/notice/list`，改为：

- `GET /system/message/my-messages` 加载最新 10 条持久消息；
- `GET /system/message/unread-count` 初始化未读数；
- 点击消息调用 `/system/message/mark-read/{id}`；
- “全部已读”调用 `/system/message/batch-mark-read`；
- 移除假数据 fallback，接口失败时显示空状态。

## 3. 验证

| 检查 | 结果 |
|---|---|
| `mvn -B test`（Docker） | ✅ 29 tests / 0 failures / 0 skipped |
| 派工后 technician 消息列表 | ✅ 有持久消息 |
| 未读数接口 | ✅ > 0 |
| 前端 `npm run build` | ✅ |

## 4. 仍待处理

1. 独立消息中心页面（当前只有头部下拉）。
2. 消息清理/过期策略、未读全部已读。
3. 邮件/短信通知持久化与重试。
4. 数据权限、SSO、SaaS。
5. CI Ubuntu + Docker 实跑。
