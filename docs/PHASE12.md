# Phase 12：LDAP/AD 企业登录

日期：2026-11-28
版本：v0.8.0

## 1. 目标

在不引入 Spring Security 的前提下，为私有化部署增加可选的 LDAP/AD 认证：

- 默认关闭，关闭时行为与 v0.7 完全一致；
- 支持“直接 DN 绑定”和“服务账号搜索 + 用户绑定”两种模式；
- 默认只认证本地已存在用户；可选自动开户并分配默认角色；
- 支持本地密码兜底（应急管理员），可配置关闭；
- 不记录 LDAP 密码，操作日志对密码/令牌字段脱敏。

## 2. 配置

通过环境变量（Spring relaxed binding）：

| 变量 | 说明 |
|---|---|
| `AUTH_LDAP_ENABLED` | 默认 false |
| `AUTH_LDAP_URL` | `ldap://host:389` 或 `ldaps://host:636` |
| `AUTH_LDAP_BASE_DN` | 搜索模式基准 DN |
| `AUTH_LDAP_USER_SEARCH_FILTER` | 默认 `(uid={0})`；AD 常用 `(sAMAccountName={0})` |
| `AUTH_LDAP_USER_DN_PATTERN` | 直接绑定模式，如 `uid={0},ou=people,dc=example,dc=com` |
| `AUTH_LDAP_BIND_DN` / `AUTH_LDAP_BIND_PASSWORD` | 搜索模式服务账号；为空则匿名搜索 |
| `AUTH_LDAP_DISPLAY_NAME_ATTRIBUTE` | 默认 cn |
| `AUTH_LDAP_EMAIL_ATTRIBUTE` | 默认 mail |
| `AUTH_LDAP_AUTO_PROVISION` | 默认 false |
| `AUTH_LDAP_DEFAULT_ROLE_CODE` | 自动开户角色，如 technician |
| `AUTH_LDAP_LOCAL_FALLBACK` | 默认 true；严格 SSO 环境建议 false |
| `AUTH_LDAP_CONNECT_TIMEOUT_MS` / `AUTH_LDAP_READ_TIMEOUT_MS` | 默认 5000 |

## 3. 认证流程

1. 验证码校验保持必填。
2. LDAP 开启时优先 LDAP 认证：
   - 直接模式：`user-dn-pattern` 替换用户名 → bind；
   - 搜索模式：服务账号搜索用户 DN → 用户 DN + 密码 bind。
3. 本地用户不存在：
   - `auto-provision=false` → 拒绝，提示联系管理员；
   - `auto-provision=true` → 创建用户（随机本地密码）、分配默认角色。
4. 本地用户存在但被禁用 → 拒绝。
5. LDAP 密码错误/不可用：
   - `local-fallback=true` 且本地密码正确 → 本地兜底登录，`authSource=local-fallback`；
   - 否则拒绝；LDAP 不可用返回 503 类提示。
6. 登录响应新增 `authSource`（local / ldap / local-fallback）。

## 4. 安全处理

- 用户名做 RFC 4515 过滤器和 RFC 4514 DN 转义，防止目录注入。
- 空密码在 bind 前拒绝，避免匿名绑定绕过。
- LDAP 异常按 INVALID/UNAVAILABLE/CONFIGURATION 分类，不把目录结构返回给前端。
- 操作日志对 `password/passwd/pwd/secret/token` 字段脱敏，避免登录/重置密码参数落库。
- LDAP 服务账号密码只放环境文件（600），不进入仓库。
- `ldaps` 使用 JVM 信任库；企业自签证书需把 CA 导入运行用户信任库。

## 5. 验证

| 检查 | 结果 |
|---|---|
| `LdapAuthenticatorTest`（UnboundID 内存 LDAP） | ✅ 7 tests：搜索/直接绑定、错误密码、空密码、注入、不可用 |
| `LdapLoginApiTest`（MySQL/Redis + 内存 LDAP） | ✅ 4 tests：预开户、自动开户+角色、本地兜底、错误密码 |
| 全量 `mvn -B clean verify` | ✅ 49 tests / 0 failures / 3 skipped |
| 操作日志脱敏 | ✅ 登录参数 password 显示为 `***` |
| 前端构建 | ✅ |
| v0.8.0 交付链冒烟 | ✅ 安装→备份→恢复→回滚注入→正常升级 |
| v0.8.0 容器冒烟 | ✅ 健康/版本/401/登录/模板/工单/消息/清理/邮件保护 |

## 6. 仍待处理

1. OIDC/企业微信/钉钉登录。
2. LDAP 组 → 本地角色映射（当前只支持默认角色）。
3. MFA、登录失败锁定、密码策略。
4. LDAP 连接测试页面/管理 UI（当前用环境变量 + 登录验证）。
5. 真实 AD/LDAPS 环境验收（自签 CA、referral、嵌套组）。
