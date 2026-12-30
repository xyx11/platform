# v0.8.0 LDAP/AD 企业登录

日期：2026-11-28
主题：可选 LDAP/AD 认证、自动开户、本地兜底、敏感日志脱敏

## 包含

- `auth.ldap.*` 配置（环境变量注入），默认关闭。
- 直接 DN 绑定与服务账号搜索两种模式。
- 本地用户优先；`auto-provision` 可选自动开户并分配默认角色。
- `local-fallback` 可配置的本地密码兜底。
- 登录响应 `authSource`（local / ldap / local-fallback）。
- RFC 4515/4514 转义、空密码拒绝、错误归类。
- 操作日志对 password/token/secret 字段脱敏。
- 新增 UnboundID LDAP 单元测试与 MySQL/Redis 端到端登录测试。

## 不包含

- OIDC/企业微信/钉钉、LDAP 组角色映射、MFA、登录失败锁定。
- LDAP 管理 UI/连接测试页面。
- 数据权限重做、License、短信。

## 验证

- `mvn -B clean verify`：49 tests / 0 failures / 3 skipped（含 7 个 LDAP 单元测试、4 个 LDAP 登录集成测试）。
- 登录参数脱敏：`password` 落库为 `***`。
- 前端构建通过。
- 发布包 v0.8.0：`verify-package.sh` 校验和/布局通过（约 112MB）。
- process 模式交付链：安装→健康/版本→备份→恢复→失败回滚→正常升级通过。
- v0.8.0 容器冒烟：健康/版本/401/登录/模板/工单/消息/清理/邮件保护通过。

## 升级

1. 默认 `AUTH_LDAP_ENABLED=false`，升级后行为不变。
2. 启用 LDAP 前先确认本地用户/角色存在，或设置 `AUTH_LDAP_AUTO_PROVISION=true` + `AUTH_LDAP_DEFAULT_ROLE_CODE`。
3. 严格 SSO 环境设置 `AUTH_LDAP_LOCAL_FALLBACK=false`；保留本地管理员应急时保持 true。
4. 自签 LDAPS 证书需导入运行用户 JVM 信任库。
5. 升级后检查 `/actuator/info` 为 0.8.0。

## 已知限制

- 仅支持密码绑定，不支持 SASL/Kerberos。
- 仅支持默认角色，未实现 LDAP group → role 映射。
- 自动开户存在并发重复创建风险（用户名唯一约束会拒绝后一次），需重试登录。
