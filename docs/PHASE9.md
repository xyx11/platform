# Phase 9：独立消息中心页面

日期：2026-11-28

## 1. 页面

新增 `/system/message`：

- 全部消息 / 未读消息 tabs；
- 消息级别、标题、内容、已读状态、时间；
- 单条标记已读、本页全部已读、删除自己的消息；
- 分页、未读总数。

顶部通知铃铛“查看全部”跳转该页面。

## 2. 后端

- `GET /system/message/my-messages` 支持 `isRead` 过滤。
- `DELETE /system/message/my/{id}`：仅接收者本人可删。
- `mark-read` 增加接收者校验，不能操作他人消息。
- 保留管理员消息列表/发送接口。

## 3. 验证

| 检查 | 结果 |
|---|---|
| `mvn -B test`（Docker） | ✅ 29 tests / 0 failures / 0 skipped |
| 消息未读过滤 | ✅ 集成测试 |
| 标记已读 | ✅ |
| 删除自己的消息 | ✅ |
| 前端 `npm run build` | ✅ |

## 4. 仍待处理

1. 消息过期/批量清理。
2. 通知模板、邮件/短信重试。
3. 数据权限、SSO、SaaS。
4. CI Ubuntu + Docker 实跑。
