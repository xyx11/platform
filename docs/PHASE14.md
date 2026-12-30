# Phase 14：通用 OIDC / 企业 IdP 登录

日期：2026-11-28
版本：v0.10.0

## 1. 目标

在 LDAP 之外增加标准 OIDC 授权码登录，覆盖 Keycloak、Azure AD、企业微信/钉钉 OIDC 网关等场景：

- 默认关闭，关闭时登录页不显示入口；
- 授权码 + PKCE（S256）+ state + nonce；
- 后端校验 ID Token 签名、iss、aud、exp、nonce；
- 后端回调只签发一次性登录码，令牌不经过浏览器地址栏；
- 支持已有用户映射与可选自动开户；
- 前端增加“企业登录”按钮与回调页。

## 2. 配置

| 变量 | 说明 |
|---|---|
| `AUTH_OIDC_ENABLED` | 默认 false |
| `AUTH_OIDC_ISSUER` | IdP issuer，如 `https://idp.example.com/realms/platform` |
| `AUTH_OIDC_CLIENT_ID` / `AUTH_OIDC_CLIENT_SECRET` | OIDC 客户端 |
| `AUTH_OIDC_REDIRECT_URI` | 后端回调，如 `https://platform/api/auth/oidc/callback` |
| `AUTH_OIDC_FRONTEND_CALLBACK_URL` | 前端回调，如 `https://platform/#/oidc-callback` |
| `AUTH_OIDC_USERNAME_CLAIM` | 默认 `preferred_username`；可改 `email`/`sub` |
| `AUTH_OIDC_DISPLAY_NAME_CLAIM` / `EMAIL_CLAIM` | 展示名/邮箱 claim |
| `AUTH_OIDC_AUTO_PROVISION` / `DEFAULT_ROLE_CODE` | 自动开户与默认角色 |
| `AUTH_OIDC_PROVIDER_NAME` | 登录页按钮文案 |
| `AUTH_OIDC_TIMEOUT_SECONDS` | 发现/Token/JWKS 请求超时 |

## 3. 流程

1. 前端 `GET /auth/oidc/config` 判断是否显示按钮。
2. `GET /auth/oidc/authorize`：生成 state/nonce/verifier，state 存 Redis 5 分钟，返回 IdP 授权 URL。
3. 浏览器跳 IdP，授权后回到 `GET /auth/oidc/callback`：
   - 校验 state（一次性）；
   - 用 code + code_verifier 换取 token；
   - 校验 ID Token（RS256、iss、aud、exp、nonce）；
   - 映射/自动开户用户；
   - 生成 120 秒一次性登录码，重定向前端 `#/oidc-callback?code=...`。
4. 前端调用 `POST /auth/oidc/exchange` 换取 Sa-Token 与 refresh token；`authSource=oidc`。
5. 前端 `/auth/me` 拉取角色/权限后进入首页。

## 4. 安全处理

- state/nonce/PKCE S256，防止 CSRF、重放、授权码拦截。
- ID Token 必须 RS* 签名，JWKS 缓存 10 分钟，kid 未知时强制刷新一次。
- 校验 issuer、audience、exp（60 秒时钟偏移）、nonce。
- 一次性登录码 TTL 120 秒，不把 access/refresh token 放入 URL。
- 前端回调页无 token 也可访问，但只认一次性 code。
- 客户端密钥仅环境文件；操作日志不含 OIDC token。
- 自动开户用户随机本地密码，不能绕过 OIDC 本地登录。

## 5. 验证

| 检查 | 结果 |
|---|---|
| `OidcLoginApiTest`（本地 mock IdP） | ✅ 3 tests：完整登录+自动开户、非法 state、公开配置 |
| 全量 `mvn -B clean verify` | ✅ 57 tests / 0 failures / 3 skipped |
| 前端构建 | ✅ |
| v0.10.0 交付链冒烟 | ✅ 安装→备份→恢复→回滚→正常升级 |
| v0.10.0 容器冒烟 | ✅ 健康/版本/401/登录/模板/工单/消息/清理/邮件保护 |

## 6. 仍待处理

1. 真实 Keycloak/Azure AD/企业微信 OIDC 网关验收。
2. OIDC 组/角色 claim 映射（当前仅默认角色）。
3. 前端错误文案细分（state 过期/IdP 拒绝/用户未开通）。
4. 多 IdP 并存与租户级配置。
5. MFA、密码过期、会话并发限制。
