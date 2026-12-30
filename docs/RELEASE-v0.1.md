# v0.1 内部试用基线

日期：2026-11-28
形态：私有化单租户、单进程、模块化单体
场景：制造业设备维修工单

## 包含

- `mp-system` 单进程：认证 + 系统管理 + 工作流 + 表单 + 维修工单。
- Flyway 迁移 V1–V9：业务表、admin 种子、Flowable 表与属性、维修工单/权限、command 清理。
- Sa-Token RBAC：`@SaCheckPermission` + `StpInterfaceImpl`，admin 通配，普通角色按数据库权限。
- Refresh token：登录签发（Redis 7 天），`/auth/refresh` 一次性轮换。
- 未登录接口返回 HTTP 401；前端统一刷新/回登录。
- MySQL 8 + Redis 的真实 HTTP 集成测试。
- 离线镜像：`dist/micro-platform-system-v0.1.tar`（需在具备基础镜像的环境构建；本地已用 Ubuntu+JRE+fonts 验证）。
- 维修工单：报修 → 派工 → 开始维修 → 提交验收 → 验收完成，附两个角色种子。
- 前端：Vue 3 + Element Plus，维修工单页面、路由、菜单。
- 健康检查：`/actuator/health` 公开且不返回 details；其他 actuator 不暴露。
- 构建门禁：后端 `mvn clean verify`（含 MySQL 8 Testcontainers 迁移测试），前端 `npm ci && npm run build`。

## 不包含/未验证

- SaaS 多租户、计费、租户套餐。
- 网关、Nacos、mp-auth 独立服务（已归档）。
- Flowable 流程驱动工单（当前为显式状态机）。
- 用户技能/班组匹配（派工已支持用户下拉，尚未按技能过滤）。
- 租户/command/job/generator 模块（已归档并清理表/菜单）。
- 正式 Docker 基础镜像来源（离线验证使用 Ubuntu 24.04 + Temurin JRE + fonts 的本地基础镜像）。
- Linux + MySQL 8 的全新安装回归（本机为 macOS/MySQL 9.3）。
- 等保/信创/渗透测试。

## 本地启动

```bash
export JAVA_HOME=/path/to/jdk-17

# 1) MySQL/Redis 可用，并建一个空库
mysql -uroot -p -e "CREATE DATABASE micro_platform DEFAULT CHARACTER SET utf8mb4;"

# 2) 打包
mvn -DskipTests package

# 3) 启动（按需覆盖 datasource/redis）
java -jar mp-system/target/mp-system-1.0.0.jar

# 4) 前端
cd mp-vue && npm ci && npm run dev
```

默认账号：`admin/admin123`（首次登录后修改）。

## 冒烟清单

1. 空库启动，Flyway 自动应用 V1–V6。
2. `admin/admin123` 登录。
3. 创建维修工单 → 派工 → 开始 → 提交验收 → 验收。
4. 非管理员账号调用未授权动作返回 403。
5. `/actuator/health` 返回 UP。
6. `/system/command/**` 返回 404。

## 下一步

- 工单接 Flowable 或明确长期状态机方案。
- 用户选择器 + 前端按钮权限。
- 补集成测试；Linux/MySQL 8 与 Docker 回归。
- 登录/越权/Flyway/工单流转集成测试（已覆盖；可继续补异常分支）。
- Docker/离线包 + Linux/MySQL 8 回归。
