# ADR 0009：OIDC 授权码 + 一次性登录码

日期：2026-11-28
状态：已采纳（v0.10.0）

## 背景

LDAP 覆盖 AD，但企业微信/钉钉/Keycloak/Azure AD 通常提供 OIDC。需要在不引入 Spring Security 双栈的前提下增加标准 SSO，并避免把令牌放进浏览器 URL。

## 决策

1. **通用 OIDC，而非厂商专有协议**：通过 discovery 自动获取 authorize/token/jwks，兼容标准 IdP；企业微信/钉钉可用其 OIDC 网关。
2. **授权码 + PKCE + state + nonce**：机密客户端仍启用 PKCE，降低授权码拦截风险。
3. **后端校验 ID Token**：RS* 签名、iss、aud、exp、nonce；JWKS 缓存，kid 未知刷新一次。
4. **一次性登录码**：callback 不直接返回 Sa-Token，而是 120 秒一次性 code；前端 exchange 换取 token，避免 token 进入地址栏/Referer/日志。
5. **映射优先，自动开户可选**：默认只允许已存在本地用户；自动开户必须显式开启并指定默认角色。
6. **无新表**：OIDC 用户沿用 `sys_user`，外部 subject 暂不落库；后续多 IdP 需要 `sys_user_identity`。

## 后果

- 登录页多一个企业登录入口；未启用时完全无感。
- 前端需要新增 `/oidc-callback` 公共路由。
- 当前仅默认角色，未实现 OIDC 组/claim 映射；多 IdP 需扩展身份绑定表。
- IdP 元数据/JWKS 缓存 10 分钟；密钥轮换时首次校验可能多一次刷新。

## 备选方案

- **Spring Security OAuth2 Client**：与 Sa-Token 双栈冲突，否决。
- **token 直接放 URL fragment**：实现简单但泄露面大，否决。
- **前端直接换 token**：需要把 client_secret 放前端，否决。
