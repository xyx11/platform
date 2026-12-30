# v0.13.0 密码生命周期

日期：2026-11-28
主题：密码过期强制修改、历史密码禁止复用

## 包含

- V15 `sys_user.password_update_time` 与 `sys_password_history`。
- `AUTH_SECURITY_PASSWORD_EXPIRE_DAYS`：本地密码过期后返回一次性 ticket，改密后签发 token。
- `AUTH_SECURITY_PASSWORD_HISTORY_COUNT`：禁止复用最近 N 次密码（默认 5）。
- 新增用户/重置/修改/忘记密码/批量重置统一执行密码策略与历史校验。
- 前端登录页密码过期弹窗；MFA 后过期同样处理。
- 修改成功更新密码时间并记录历史。

## 不包含

- 会话并发限制（仍使用 Sa-Token 当前配置）。
- 密码过期提醒邮件/提前通知。
- 导入用户逐行密码策略校验。

## 验证

- `PasswordLifecycleApiTest`：过期登录、弱密码拒绝、改密、再次登录、历史拒绝。
- 全量 `mvn -B clean verify`：64 tests / 0 failures / 3 skipped。
- 前端构建通过。
- 发布包 v0.13.0：`verify-package.sh` 校验和/布局通过（约 112MB）。
- process 模式交付链：安装→健康/版本→备份→恢复→失败回滚→正常升级通过。
- v0.13.0 容器冒烟：健康/版本/401/登录/模板/工单/消息/清理/邮件保护通过。

## 升级

1. 默认 `AUTH_SECURITY_PASSWORD_EXPIRE_DAYS=0`，升级后不会强制改密。
2. 如需启用，先确认存量用户 `password_update_time` 回填结果，并提前通知用户。
3. 历史密码表从升级后开始积累；历史校验对存量密码不追溯。
4. 升级后检查 `/actuator/info` 为 0.13.0。
