# v0.10.0 通用 OIDC 登录

日期：2026-11-28
主题：OIDC 授权码 + PKCE、ID Token 校验、一次性登录码、企业登录入口

## 包含

- 通用 OIDC 登录（默认关闭）：发现文档、JWKS、Token 交换。
- state/nonce/PKCE S256，ID Token 校验 iss/aud/exp/nonce/RS* 签名。
- 后端回调只签发 120 秒一次性 code，前端 `/auth/oidc/exchange` 换令牌。
- 登录页“企业登录”按钮（按配置显示）。
- 前端 `/oidc-callback` 回调页，支持错误提示。
- 已有用户映射；可选自动开户 + 默认角色。
- 登录响应 `authSource=oidc`。

## 不包含

- 多 IdP/租户级配置、OIDC 组 claim → 角色映射。
- 企业微信/钉钉专有协议（需其 OIDC/网关）。
- MFA、密码过期、会话并发限制。

## 验证

- `mvn -B clean verify`：57 tests / 0 failures / 3 skipped（含 OIDC 3 个端到端测试）。
- mock IdP 完成 authorize → callback → exchange → 自动开户/角色验证。
- 非法 state 重定向 `error=oidc_failed`。
- 前端构建通过。
- 发布包 v0.10.0：`verify-package.sh` 校验和/布局通过（约 112MB）。
- process 模式交付链：安装→健康/版本→备份→恢复→失败回滚→正常升级通过。
- v0.10.0 容器冒烟：健康/版本/401/登录/模板/工单/消息/清理/邮件保护通过。

## 升级

1. 默认 `AUTH_OIDC_ENABLED=false`，升级后登录页不变。
2. 在 IdP 注册后端回调 `.../api/auth/oidc/callback` 与前端回调 `.../#/oidc-callback`。
3. 配置 issuer/client/secret/redirect；严格场景关闭自动开户。
4. 升级后检查 `/actuator/info` 为 0.10.0。
