# Phase 13：账户安全与 LDAP 组映射

日期：2026-11-28
版本：v0.9.0

## 1. LDAP 组 → 角色映射

- `AUTH_LDAP_MEMBER_OF_ATTRIBUTE`：用户组属性，AD 默认 `memberOf`；其他目录可配置。
- `AUTH_LDAP_GROUP_ROLE_MAP`：`groupDn=roleCode;groupDn=roleCode`，组 DN 大小写不敏感。
- 自动开户时按用户所在组映射角色；多个组取并集；没有匹配时回退 `AUTH_LDAP_DEFAULT_ROLE_CODE`。
- 已存在的本地用户登录不自动改角色，避免 LDAP 组变更覆盖本地授权；后续可加 `sync-roles-on-login`。
- 映射到不存在的角色会告警并忽略；最终无可用角色则拒绝自动开户。

## 2. 登录失败锁定

- 新增 `auth.security.*`：
  - `enabled`（默认 true）
  - `max-failures`（默认 5）
  - `lock-minutes`（默认 15）
  - `failure-window-minutes`（默认 15）
- 按 `用户名 + IP` 哈希键计数，避免攻击者恶意锁定某个全局账号。
- 密码错误/LDAP 凭据错误计入；验证码错误、用户禁用、LDAP 不可用/配置错误不计数。
- 达到上限后返回 code `429`，提示剩余分钟；成功登录清除计数。
- Redis 异常时按未锁定处理（fail-open），登录本身仍依赖 Redis，避免误锁全体用户。

## 3. 密码策略

- 新增 `auth.security.password-*`：
  - 最小 8 位、最大 72 位（BCrypt 有效长度）
  - 默认要求大写、小写、数字；特殊字符可选
- 应用于：新增用户、管理员重置密码、个人修改密码、忘记密码重置、批量重置。
- 导入用户暂不逐行校验，避免历史数据导入中断；需在导入后强制改密或单独清理。

## 4. API 行为

- 登录凭据错误返回 body `code=400`，不再被控制器包成 500。
- 登录锁定返回 body `code=429`。
- `AuthController` 对 `BusinessException` 保留原 code；其他异常只返回通用提示并记录日志。
- 操作日志继续对 password/token/secret 字段脱敏。

## 5. 验证

| 检查 | 结果 |
|---|---|
| `LdapAuthenticatorTest` | ✅ 7 tests，含组属性读取 |
| `LdapLoginApiTest` | ✅ 4 tests，含组→角色自动开户 |
| `LoginLockoutApiTest` | ✅ 5 次失败后正确密码返回 429 |
| `PasswordPolicyTest` | ✅ 4 tests |
| 全量 `mvn -B clean verify` | ✅ 54 tests / 0 failures / 3 skipped |
| 操作日志脱敏 | ✅ password 写入 `***` |
| v0.9.0 交付链冒烟 | ✅ 安装→备份→恢复→回滚注入→正常升级 |
| v0.9.0 容器冒烟 | ✅ 健康/版本/401/登录/模板/工单/消息/清理/邮件保护 |

## 6. 仍待处理

1. LDAP `sync-roles-on-login`/组变更同步、嵌套组。
2. OIDC/企业微信/钉钉。
3. MFA、会话并发限制、登录通知。
4. 密码过期/历史密码禁止复用。
5. 真实 AD/LDAPS 环境验收。
