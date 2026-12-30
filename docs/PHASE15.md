# Phase 15：MFA（TOTP）与两阶段登录

日期：2026-11-28
版本：v0.11.0

## 1. 目标

为本地/LDAP/OIDC 登录增加可选的 TOTP 二次验证：

- 用户可在个人中心绑定身份验证器；
- 第一因素通过后不直接发 token，而是返回短期 ticket；
- 验证 6 位 TOTP 后才签发 Sa-Token；
- 管理员可重置用户 MFA；
- 默认不影响未绑定用户。

## 2. 数据与密钥

- V13 新增 `sys_user_mfa`：
  - `user_id` 主键
  - `secret`：AES-GCM 加密的 Base32 secret
  - `enabled`：0 待确认 / 1 已启用
  - 时间字段
- `AUTH_MFA_SECRET_KEY`：Base64 32 字节 AES 密钥（必须由运维生成并妥善保存）。
- 密钥变更会导致已有 secret 无法解密，必须重置用户 MFA。
- 未配置密钥时绑定返回 503，登录不受影响。

## 3. 流程

### 绑定

1. `POST /auth/mfa/setup`（需登录）生成 secret/otpauth URI，写入待确认记录。
2. 用户用身份验证器扫码/手输，提交 `POST /auth/mfa/enable` 的 6 位验证码。
3. 校验通过后 `enabled=1`；个人中心显示“已启用”。

### 登录

1. 第一因素（本地密码/LDAP/OIDC）成功后，若 MFA 已启用：
   - 不创建 Sa-Token；
   - 写登录日志“等待 MFA 验证”；
   - Redis 生成 5 分钟一次性 ticket；
   - 返回 `mfaRequired=true`、`mfaTicket`，无 accessToken。
2. 前端弹出验证码输入，调用 `POST /auth/mfa/verify`。
3. ticket 一次性消费，TOTP 通过后签发 token，`authSource` 保持原来源。
4. 验证码错误则 ticket 失效，需重新登录。

### 关闭/重置

- 用户：`POST /auth/mfa/disable` + 当前验证码。
- 管理员：`DELETE /system/user/{userId}/mfa`（`system:user:edit`）。

## 4. 安全处理

- TOTP 默认 6 位/30 秒，允许前后 1 个窗口。
- secret 使用 AES-GCM 加密存储；密钥仅环境文件。
- ticket 一次性、5 分钟 TTL；不把 token 放入 ticket。
- 未绑定用户登录行为不变。
- MFA 验证接口不暴露用户是否存在（ticket 无效统一提示）。
- 当前未实现恢复码；丢失设备由管理员重置。

## 5. 验证

| 检查 | 结果 |
|---|---|
| `TotpTest`（RFC 6238 向量 + 加解密） | ✅ 4 tests |
| `MfaLoginApiTest`（登录→ticket→错误码→正确码） | ✅ 1 test |
| 全量 `mvn -B clean verify` | ✅ 62 tests / 0 failures / 3 skipped |
| 前端构建 | ✅ |
| v0.11.0 交付链冒烟 | ✅ 安装→备份→恢复→回滚→正常升级 |
| v0.11.0 容器冒烟 | ✅ 健康/版本/401/登录/模板/工单/消息/清理/邮件保护 |

## 6. 仍待处理

1. 恢复码/备用验证方式。
2. MFA ticket 错误尝试限速/锁定。
3. WebAuthn/短信 MFA。
4. 密码过期/历史密码、会话并发限制。
5. 真实 IdP/LDAP + MFA 组合验收。
