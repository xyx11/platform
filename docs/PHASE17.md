# Phase 17：密码生命周期与强制改密

日期：2026-11-28
版本：v0.13.0

## 1. 密码过期

- V15 给 `sys_user` 增加 `password_update_time`，存量数据回填为 `create_time`。
- 配置 `AUTH_SECURITY_PASSWORD_EXPIRE_DAYS`：
  - 0（默认）不过期；
  - >0 时，本地密码登录超过 N 天返回 `passwordExpired=true` 与 10 分钟一次性 ticket，不签发 token。
- 仅本地/local-fallback 登录检查过期；LDAP/OIDC 不检查本地密码有效期。
- MFA 开启时先完成 MFA，再检查密码过期。
- `POST /auth/password/expire`：ticket + 新密码；策略/历史校验通过后更新密码并签发 token。
- 修改成功后更新 `password_update_time`。

## 2. 历史密码

- V15 新增 `sys_password_history`（BCrypt 哈希）。
- `AUTH_SECURITY_PASSWORD_HISTORY_COUNT` 默认 5。
- 新增用户、管理员重置、个人修改、忘记密码重置、批量重置都检查：
  - 不能与当前密码相同；
  - 不能复用最近 N 次历史密码。
- 更新密码后记录历史并清理超额旧记录。
- 导入用户暂不逐行校验，导入后需改密。

## 3. 前端

- 登录页新增“密码已过期”弹窗：新密码/确认密码；成功后直接签发会话。
- MFA 验证成功后若密码过期，同样弹出改密框。
- 个人中心密码提示更新为 8 位/大写/小写/数字。

## 4. 验证

| 检查 | 结果 |
|---|---|
| `PasswordLifecycleApiTest` | ✅ 过期登录→ticket→弱密码拒绝→修改→再登录；历史密码拒绝 |
| Flyway V1–V15 | ✅ |
| 全量 `mvn -B clean verify` | ✅ 64 tests / 0 failures / 3 skipped |
| 前端构建 | ✅ |
| v0.13.0 交付链冒烟 | ✅ 安装→备份→恢复→回滚→正常升级 |
| v0.13.0 容器冒烟 | ✅ 健康/版本/401/登录/模板/工单/消息/清理/邮件保护 |

## 5. 仍待处理

1. 会话并发限制（Sa-Token 配置/单点登录策略）。
2. WebAuthn/短信 MFA、恢复码打印。
3. License/激活、安全扫描/SBOM。
4. 真实 AD/OIDC + MFA + 密码过期组合验收。
5. systemd/Nginx Linux VM 验收、GitHub Actions 远端运行。
