# v0.14.0 会话可观测与单点登录策略

日期：2026-11-28
主题：在线用户列表修复、会话元数据、可配置单点登录

## 包含

- 修复在线用户列表：正确检索 Sa-Token token、解析 loginId、读取会话。
- 在线用户详情/强制下线/批量下线按 token 精确处理。
- 登录会话写入用户名、昵称、IP、归属地、浏览器、OS、登录时间、角色。
- `SA_TOKEN_IS_CONCURRENT` / `SA_TOKEN_IS_SHARE` / `SA_TOKEN_MAX_LOGIN_COUNT` 可配置。
- 新增在线会话集成测试。

## 不包含

- 会话分页（当前上限 1000）。
- 被踢下线的前端原因提示。
- License、安全扫描。

## 验证

- `AuthWorkOrderApiTest.onlineSessionListExposesLoginMetadata` 通过。
- 全量 `mvn -B clean verify`：65 tests / 0 failures / 3 skipped。
- 前端构建通过。
- 发布包 v0.14.0：`verify-package.sh` 校验和/布局通过（约 113MB）。
- process 模式交付链：安装→健康/版本→备份→恢复→失败回滚→正常升级通过。
- v0.14.0 容器冒烟：健康/版本/401/登录/模板/工单/消息/清理/邮件保护通过。

## 升级

1. 默认会话策略不变（`is-concurrent=true`、`is-share=true`）。
2. 需要单点登录时设置 `SA_TOKEN_IS_CONCURRENT=false`、`SA_TOKEN_IS_SHARE=false`。
3. 升级后检查 `/actuator/info` 为 0.14.0。
