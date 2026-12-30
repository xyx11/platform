# Phase 18：会话可观测与单点登录策略

日期：2026-11-28
版本：v0.14.0

## 1. 在线会话修复

原在线用户列表直接扫描 `satoken:*` 并按错误方式解析 token，实际返回空列表。本阶段改为：

- 使用 `StpUtil.searchTokenValue` 检索 token key；
- 去掉 `Authorization:login:token:` 前缀得到 token；
- `getLoginIdByToken(token)` + `getSessionByLoginId(loginId, false)` 获取会话；
- 查看详情/强制下线同样按 token 解析 loginId；
- 强制下线改用 `logoutByTokenValue`，精确踢出指定 token；
- 批量下线同步修复。

## 2. 登录会话元数据

`AuthService.issueLogin` 现在写入：

- `userName`、`nickName`
- `loginIp`、`loginLocation`
- `browser`、`os`
- `loginTime`
- `roleKey`/`roleName`（角色编码集合）

在线用户页面可看到完整登录信息与在线时长。

## 3. 单点登录配置

Sa-Token 会话策略改为环境变量可配：

| 变量 | 默认 | 说明 |
|---|---|---|
| `SA_TOKEN_IS_CONCURRENT` | true | false 时同账号新登录踢掉旧会话 |
| `SA_TOKEN_IS_SHARE` | true | 同账号是否共享 token |
| `SA_TOKEN_MAX_LOGIN_COUNT` | 12 | 最大并发登录数 |

严格单点登录建议：`SA_TOKEN_IS_CONCURRENT=false`、`SA_TOKEN_IS_SHARE=false`。

## 4. 验证

| 检查 | 结果 |
|---|---|
| `AuthWorkOrderApiTest.onlineSessionListExposesLoginMetadata` | ✅ 当前 token 出现在在线列表，用户名/时间/浏览器非空 |
| 全量 `mvn -B clean verify` | ✅ 65 tests / 0 failures / 3 skipped |
| 前端构建 | ✅ |
| v0.14.0 交付链冒烟 | ✅ 安装→备份→恢复→回滚→正常升级 |
| v0.14.0 容器冒烟 | ✅ 健康/版本/401/登录/模板/工单/消息/清理/邮件保护 |

## 5. 仍待处理

1. 会话列表分页（当前最多 1000）。
2. 单点登录策略的前端提示（被踢下线原因）。
3. License/激活、安全扫描/SBOM。
4. 真实 AD/OIDC + MFA + 密码过期组合验收。
5. systemd/Nginx Linux VM 验收、GitHub Actions 远端运行。
