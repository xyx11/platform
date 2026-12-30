# v0.12.0 MFA 恢复码与验证限速

日期：2026-11-28
主题：一次性恢复码、MFA ticket 尝试限制

## 包含

- V14 `sys_user_mfa_recovery`：BCrypt 存储、一次性使用、8 个恢复码。
- 启用 MFA 时返回恢复码（只显示一次）；个人中心展示与保存提示。
- `POST /auth/mfa/recovery-codes` 重新生成，旧码失效。
- 登录支持 TOTP 或恢复码；恢复码使用后立即失效。
- ticket 5 分钟内最多 5 次验证，超限返回 429。
- 前端登录/OIDC 回调支持恢复码输入与失败重试。

## 不包含

- WebAuthn/短信 MFA。
- 密码过期/历史密码、会话并发限制。
- 恢复码打印/下载文件（仅页面展示）。

## 验证

- `TotpTest`：4 tests。
- `MfaLoginApiTest`：TOTP、恢复码一次有效、重复使用失败。
- 全量 `mvn -B clean verify`：62 tests / 0 failures / 3 skipped。
- 前端构建通过。
- 发布包 v0.12.0：`verify-package.sh` 校验和/布局通过（约 113MB）。
- process 模式交付链：安装→健康/版本→备份→恢复→失败回滚→正常升级通过。
- v0.12.0 容器冒烟：健康/版本/401/登录/模板/工单/消息/清理/邮件保护通过。

## 升级

1. 已有 MFA 用户升级后没有恢复码；可在个人中心“重新生成恢复码”。
2. 新启用 MFA 会自动生成 8 个恢复码。
3. 升级后检查 `/actuator/info` 为 0.12.0。
