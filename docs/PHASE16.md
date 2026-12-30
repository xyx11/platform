# Phase 16：MFA 恢复码与验证限速

日期：2026-11-28
版本：v0.12.0

## 1. 恢复码

- V14 新增 `sys_user_mfa_recovery`：
  - `user_id`、`code_hash`（BCrypt）、`used`、时间字段。
- 启用 MFA 时生成 8 个一次性恢复码，格式 `XXXXX-XXXXX`，只显示一次。
- 校验顺序：TOTP → 恢复码；恢复码使用后标记 `used=1`，不可复用。
- `POST /auth/mfa/recovery-codes`：输入当前 TOTP 后重新生成，旧恢复码全部失效。
- 关闭 MFA/管理员重置时同时删除恢复码。
- 前端个人中心在启用后展示恢复码，并提供“我已保存/重新生成”。

## 2. MFA ticket 尝试限速

- ticket 不再在第一次验证时立即删除，而是先校验：
  - 同一 ticket 5 分钟内最多 5 次尝试；
  - 超过后返回 429，并删除 ticket；
  - 成功后删除 ticket 与计数。
- 前端验证失败保留弹窗，可重试；超过次数需重新登录。

## 3. 安全处理

- 恢复码只存 BCrypt 哈希，不支持反查。
- 恢复码在登录 ticket 通过后使用，仍受 ticket 限速；不能绕过第一因素。
- 重新生成恢复码需要当前 TOTP，不能仅凭会话。
- MFA 管理员重置删除 MFA 与恢复码。

## 4. 验证

| 检查 | 结果 |
|---|---|
| `TotpTest` | ✅ 4 tests |
| `MfaLoginApiTest` | ✅ TOTP 登录 + 恢复码一次有效 + 重复失败 |
| `FlywayMigrationTest` | ✅ V1–V14 |
| 全量 `mvn -B clean verify` | ✅ 62 tests / 0 failures / 3 skipped |
| 前端构建 | ✅ |
| v0.12.0 交付链冒烟 | ✅ 安装→备份→恢复→回滚→正常升级 |
| v0.12.0 容器冒烟 | ✅ 健康/版本/401/登录/模板/工单/消息/清理/邮件保护 |

## 5. 仍待处理

1. WebAuthn/短信 MFA。
2. 密码过期/历史密码、会话并发限制。
3. 真实 IdP/LDAP + MFA + 恢复码验收。
4. systemd/Nginx Linux VM 验收、GitHub Actions 远端运行。
