# v0.11.0 MFA（TOTP）

日期：2026-11-28
主题：TOTP 绑定、两阶段登录、管理员重置

## 包含

- `sys_user_mfa`（V13），secret 使用 AES-GCM 加密。
- 个人中心“安全设置（MFA）”：生成密钥/otpauth URI、输入验证码启用/关闭。
- 两阶段登录：第一因素返回 `mfaRequired` + 5 分钟一次性 ticket；`/auth/mfa/verify` 验证后签发 token。
- 本地、LDAP、OIDC 登录统一接入 MFA。
- 管理员重置 MFA：`DELETE /system/user/{userId}/mfa`。
- `AUTH_MFA_*` 配置；未配置密钥时不影响正常登录。

## 不包含

- 恢复码、WebAuthn、短信 MFA。
- MFA ticket 错误尝试限速。
- 密码过期/历史密码、会话并发限制。

## 验证

- `TotpTest`：4 tests，RFC 6238 向量、窗口校验、AES-GCM 往返。
- `MfaLoginApiTest`：登录返回 ticket、错误码失败、正确码签发 token。
- 全量 `mvn -B clean verify`：62 tests / 0 failures / 3 skipped。
- 前端构建通过。
- 发布包 v0.11.0：`verify-package.sh` 校验和/布局通过（约 112MB）。
- process 模式交付链：安装→健康/版本→备份→恢复→失败回滚→正常升级通过。
- v0.11.0 容器冒烟：健康/版本/401/登录/模板/工单/消息/清理/邮件保护通过。

## 升级

1. 先生成密钥：`openssl rand -base64 32`，写入 `AUTH_MFA_SECRET_KEY`。
2. 默认未绑定用户不受影响；需要时在个人中心启用。
3. 密钥只生成一次；变更后需管理员重置所有 MFA 用户。
4. 升级后检查 `/actuator/info` 为 0.11.0。
