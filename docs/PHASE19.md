# Phase 19：离线 License 与授权状态

日期：2026-11-28
版本：v0.15.0

## 1. 模型

- RSA 2048 + SHA256 签名，离线验证，不联网。
- License 文件：
```json
{
  "payload": "<Base64(payload JSON 原文)>",
  "signature": "<Base64(RSA-SHA256 签名)>"
}
```
- payload：
```json
{
  "version": 1,
  "licenseId": "L-2026-001",
  "customer": "客户名称",
  "edition": "enterprise",
  "issuedAt": "2026-11-28T00:00:00Z",
  "expiresAt": "2027-11-28T00:00:00Z",
  "maxUsers": 100,
  "features": ["workorder", "sso"]
}
```
- 验证时直接校验 payload 原文，不重新序列化，避免 JSON 字段顺序影响签名。

## 2. 配置

```bash
LICENSE_ENABLED=false
LICENSE_ENFORCE=false          # true 时启动阻断 + 运行期业务拦截
LICENSE_FILE=/opt/micro-platform/conf/license.json
LICENSE_PUBLIC_KEY=<Base64(DER) 公钥>
LICENSE_STATE_FILE=             # 可选；默认与 License 文件同目录的 <文件名>.last-seen
LICENSE_CLOCK_ROLLBACK_TOLERANCE_SECONDS=120
```

- 默认关闭，不影响现有部署。
- `LICENSE_ENFORCE=false` 只记录状态，不阻断；`true` 时启动校验失败会阻止启动。
- 启用强制后，每次业务请求都会按当前时间判断是否到期；到期或无效返回 HTTP 403
  （`code=40301`），后台 `@Scheduled` 任务也会跳过。`/auth/**`、`/system/license/**`、
  健康检查、接口文档与静态资源保持可用，便于管理员登录、续期并重新加载。
- 时钟水位文件记录已观测到的最晚时间，检测系统时间回拨；默认写在 License 文件同目录。
  重启后仍有效，可用 `LICENSE_STATE_FILE` 指定服务用户可写的路径。
- 在线状态：`GET /system/license/status`（`system:license:query`）。
- 重新加载：`POST /system/license/reload`（`system:license:reload`）。
- 前端 `/system/license` 页面展示客户、版本、到期时间、剩余天数、功能，并提供“重新加载”按钮。

## 3. 签发工具

```bash
# 1. 生成密钥（私钥只留在签发机器）
bash scripts/license-tool.sh keygen --out /secure/license-keys

# 2. 编辑 payload.json 后签名
bash scripts/license-tool.sh sign \
  --key /secure/license-keys/private.pem \
  --payload payload.json \
  --out license.json
```

`keygen` 会输出 `LICENSE_PUBLIC_KEY` 的 Base64 DER 值。

## 4. 验证

| 检查 | 结果 |
|---|---|
| `LicenseServiceTest` | ✅ 有效/过期/篡改/强制启动/运行期到期/时钟回拨/重启水位/续期恢复 9 tests |
| `LicenseEnforcementInterceptorTest` | ✅ 有效放行/到期拦截/OPTIONS 放行/非强制兼容 4 tests |
| `LicenseScheduledGuardTest` | ✅ 到期跳过后台任务、续期后恢复 1 test |
| 工具 keygen/sign | ✅ 本机 LibreSSL 3.3.6 下生成并签名成功 |
| 全量 `mvn -B clean verify` | ✅ 69 tests / 0 failures / 3 skipped |
| 前端构建 | ✅ |
| v0.15.0 交付链冒烟 | ✅ 安装→备份→恢复→回滚→正常升级 |
| v0.15.0 容器冒烟 | ✅ 健康/版本/401/登录/模板/工单/消息/清理/邮件保护 |

## 5. 本地运行发现并修复

启动真实 MySQL/Redis + 前端后，在线用户接口暴露出 Phase 18 的回归：

- `onlineDuration` 为空的旧会话导致排序 NPE；
- 历史 token 对应会话缺少 `loginTime`，页面显示大量 `null`。

另发现登录页请求体带了 Jackson 的 `'@class'` 字段，后端拒绝并返回 500，导致页面提示“服务器内部错误”。

修复：

- 移除前端登录请求中的 `'@class'`；
- 在线列表排序空值按 0、过滤无 `loginTime` 的遗留会话、空字段返回 null；
- 后端对畸形 JSON 返回 400、对错误 HTTP 方法返回 405，不再落到 500；
- 补在线列表回归断言。

## 6. 边界

- `maxUsers`/`features` 当前只展示，不阻断登录或功能；后续可接入用户数上限/功能开关。
- 私钥泄露等于授权体系失效；密钥必须离线保管并定期轮换。
- 时钟回拨检测基于本地水位文件与允许的容差，只能提高绕过成本：拥有主机权限的人仍可
  删除水位文件或修改系统时间；高安全场景需结合 NTP、主机权限隔离与可信时间源。
- License 到期只能约束受许可的部署期限，无法阻止能接触源码的人复制或删除校验逻辑。
- 未做在线激活/吊销/审计上报。

## 7. 仍待处理

1. maxUsers/features 强制执行。
2. 在线激活、吊销列表、授权审计。
3. 安全扫描/SBOM。
4. 真实 AD/OIDC + MFA + 密码过期组合验收。
5. systemd/Nginx Linux VM 验收、GitHub Actions 远端运行。
