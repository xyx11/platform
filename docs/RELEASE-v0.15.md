# v0.15.0 离线 License

日期：2026-11-28
主题：RSA 离线授权、状态页、签发工具

## 包含

- 离线 License：RSA 2048 + SHA256，payload 原文签名。
- `LICENSE_ENABLED`/`LICENSE_ENFORCE`/`LICENSE_FILE`/`LICENSE_PUBLIC_KEY`。
- `GET /system/license/status`、`POST /system/license/reload`。
- 前端 `/system/license` 授权状态页。
- `scripts/license-tool.sh`：keygen/sign。
- 单元测试覆盖有效、过期、篡改、enforce 启动失败。

## 不包含

- maxUsers/features 强制执行。
- 在线激活/吊销/审计。
- 安全扫描/SBOM。

## 运行验证修复

真实环境启动后发现并修复：

- 登录请求误带 `'@class'` 字段导致 500，已从 Login.vue 移除；
- 在线用户列表对遗留会话排序 NPE、显示 null，已做空值/遗留会话过滤；
- 畸形 JSON 统一返回 400，错误 HTTP 方法返回 405，不再显示“服务器内部错误”；
- 补在线列表回归断言。

## 验证

- `LicenseServiceTest`：4 tests。
- 工具 keygen/sign 本机验证通过。
- 全量 `mvn -B clean verify`：69 tests / 0 failures / 3 skipped。
- 前端构建通过。
- 发布包 v0.15.0：`verify-package.sh` 校验和/布局通过（约 113MB）。
- process 模式交付链：安装→健康/版本→备份→恢复→失败回滚→正常升级通过。
- v0.15.0 容器冒烟：健康/版本/401/登录/模板/工单/消息/清理/邮件保护通过。

## 升级

1. 默认 `LICENSE_ENABLED=false`，升级无感。
2. 启用时配置公钥与 License 文件；`LICENSE_ENFORCE=true` 前先用 enforce=false 验证状态。
3. 升级后检查 `/actuator/info` 为 0.15.0。
