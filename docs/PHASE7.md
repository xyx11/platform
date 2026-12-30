# Phase 7：维修工单协作闭环

日期：2026-11-28

## 1. 工单详情

新增 `GET /system/workorder/{id}/detail`，返回：

- 工单基本信息、报修人/维修人名称；
- 事件时间线（CREATE/ASSIGN/START/SUBMIT/ACCEPT/CANCEL）；
- 评论、附件；
- 操作标记 `canComment/canAttach/canAssign/...`。

旧工单没有事件时，详情用 `reportTime` 合成一条 CREATE 事件。

## 2. 评论与附件

- `POST /system/workorder/{id}/comments`，1–1000 字；作者或 admin 可删除。
- `POST /system/workorder/{id}/attachments`：图片/PDF，最大 10MB；文件落入 `file.upload.path`，附件表记录 `file_id`。
- `GET /system/workorder/{id}/attachments/{attachmentId}/download`：按 attachmentId 解析文件，禁止路径注入；校验工单可见性。
- `DELETE /system/workorder/{id}/attachments/{attachmentId}`：上传者、经理或 admin。

新增 V11 表：

- `maint_work_order_event`
- `maint_work_order_comment`
- `maint_work_order_attachment`

新增权限：`workorder:comment`、`workorder:attach`。

## 3. 可见性

- admin / `maintenance_manager`：全部工单。
- 普通用户：`reporter_id = 当前用户 OR assignee_id = 当前用户`。
- 列表、详情、评论、附件统一校验；越权 403。
- 派工人员只返回 `technician`/`admin` 角色用户。

## 4. 通知

- 派工通知维修人；提交验收通知报修人；验收通知维修人与报修人。
- 使用现有 `WebSocketNotificationService`，best-effort，不影响业务事务。

## 5. 前端

- 工单列表新增“详情”抽屉：
  - 基本信息、流程时间线；
  - 评论列表 + 输入；
  - 附件上传/下载/删除；
  - 按钮按权限显示。
- 上传使用 Element Plus `el-upload`，下载使用 axios blob。

## 6. 验证

| 检查 | 结果 |
|---|---|
| `mvn -B test`（Docker） | ✅ 29 tests / 0 failures / 0 skipped |
| V11 + Event/Comment/Attachment | ✅ MySQL 8 通过 |
| 评论/附件上传/下载/删除 | ✅ 集成测试通过 |
| 普通用户列表可见性 | ✅ 只返回自己相关工单 |
| 时间线 | ✅ 创建事件 + 流转事件 |
| 前端 `npm run build` | ✅ |

## 7. 仍待处理

1. 评论回复/富文本、附件缩略图/对象存储/病毒扫描。
2. 通知持久化（当前仅 WebSocket 在线推送）。
3. 已完成/已取消工单的评论/附件策略可配置。
4. 数据权限、SSO、SaaS。
5. CI Ubuntu + Docker 实跑、基础镜像来源固定。

## 8. 发布

- `scripts/package.sh v0.3` → `dist/micro-platform-v0.3.tar.gz`
- `scripts/build-image-offline.sh v0.3` → `dist/micro-platform-system-v0.3.tar`
