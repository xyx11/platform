# Micro Platform - 微服务开发平台

<div align="center">

[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-green.svg)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.x-blue.svg)](https://vuejs.org/)

[简介](#简介) • [特性](#特性) • [技术栈](#技术栈) • [快速开始](#快速开始) • [模块说明](#模块说明) • [文档](#文档)

</div>

---

## 简介

Micro Platform 是一个基于 **Spring Boot 3.x** + **Vue 3** 的企业级私有化开发平台，采用模块化单体架构（`mp-common` + `mp-system` 单进程），集成了常用的企业级功能组件，帮助开发者快速构建业务系统。

> **项目状态（2026-11-28）**：Phase 0–19 / v0.15.0 交付基线，**内部试用**。v1 方向为私有化单租户 + 一个垂直流程场景 + 模块化单体；认证已合并进 `mp-system`，数据库由 Flyway 初始化，交付包提供安装/升级/备份/恢复脚本。变更、验证结果与剩余风险见 [Phase 0 记录](docs/PHASE0.md)、[Phase 1 记录](docs/PHASE1.md)、[Phase 2 记录](docs/PHASE2.md)、[Phase 3 记录](docs/PHASE3.md)、[Phase 4 记录](docs/PHASE4.md)、[Phase 5 记录](docs/PHASE5.md)、[Phase 6 记录](docs/PHASE6.md)、[Phase 7 记录](docs/PHASE7.md)、[Phase 8 记录](docs/PHASE8.md)、[Phase 9 记录](docs/PHASE9.md)、[Phase 10 记录](docs/PHASE10.md)、[Phase 11 记录](docs/PHASE11.md)、[Phase 12 记录](docs/PHASE12.md)、[Phase 13 记录](docs/PHASE13.md)、[Phase 14 记录](docs/PHASE14.md)、[Phase 15 记录](docs/PHASE15.md)、[Phase 16 记录](docs/PHASE16.md)、[Phase 17 记录](docs/PHASE17.md)、[Phase 18 记录](docs/PHASE18.md)、[Phase 19 记录](docs/PHASE19.md)、[v0.15 发布说明](docs/RELEASE-v0.15.md)、[v0.14 发布说明](docs/RELEASE-v0.14.md)、[v0.13 发布说明](docs/RELEASE-v0.13.md)、[v0.12 发布说明](docs/RELEASE-v0.12.md)、[v0.11 发布说明](docs/RELEASE-v0.11.md)、[v0.10 发布说明](docs/RELEASE-v0.10.md)、[v0.9 发布说明](docs/RELEASE-v0.9.md)、[v0.8 发布说明](docs/RELEASE-v0.8.md)、[v0.7 发布说明](docs/RELEASE-v0.7.md)、[v0.6 发布说明](docs/RELEASE-v0.6.md)、[v0.5 发布说明](docs/RELEASE-v0.5.md) 与 [ADR 0001](docs/adr/0001-product-direction-private-single-tenant-modular-monolith.md)。

### 核心能力

- 🔐 **权限管理** - 基于 RBAC 的菜单/按钮权限与登录审计
- 🔑 **企业登录** - 可选 LDAP/AD 与标准 OIDC，支持自动开户/本地应急兜底
- 🛡️ **MFA** - TOTP 二次验证、一次性恢复码、secret 加密存储
- 🔒 **密码生命周期** - 过期强制改密、历史密码禁止复用
- 👥 **会话管理** - 在线用户/强制下线、可配置单点登录
- 📜 **离线 License** - RSA 签名授权、运行期到期强制、状态页、签发工具
- 🔐 **加密 JAR 交付** - ClassFinal 字节码加密，业务源码不直接暴露给反编译器
- 📝 **工作流引擎** - 集成 Flowable BPMN 引擎，支持流程设计和表单配置
- 📊 **表单设计器** - 可视化表单设计，拖拽式组件配置
- 📋 **操作日志** - 完整的操作日志记录，支持查询和导出
- 🏢 **私有化单租户** - 一套部署一套库，交付包提供安装/升级/备份/恢复

---

## 特性

| 特性 | 说明 |
|------|------|
| 交付形态 | 模块化单体 + systemd/Nginx，发布包内置安装/升级/备份/恢复脚本 |
| 工作流引擎 | 集成 Flowable，支持 BPMN 2.0 流程定义和表单绑定 |
| 表单设计器 | 可视化表单设计，支持多种组件和校验规则 |
| 权限管理 | 菜单权限、按钮权限、RBAC、登录审计、数据权限控制 |
| 企业登录 | LDAP/AD、OIDC，自动开户/本地兜底，密码脱敏 |
| MFA | TOTP、一次性恢复码、AES-GCM secret、管理员重置 |
| 密码生命周期 | 过期强制改密、历史密码、复杂度策略 |
| 会话管理 | 在线用户、强制下线、单点登录开关 |
| License | 离线 RSA 授权、运行期到期强制、时钟回拨检测、状态查询与重新加载 |
| 操作日志 | 基于 AOP 的操作日志记录，支持自定义操作类型 |
| 缓存管理 | 多级缓存支持，支持自定义缓存注解 |
| 限流熔断 | 支持接口限流、防重复提交 |
| 响应式设计 | 支持 PC 端和移动端，自适应不同屏幕尺寸 |
| 数据权限 | 基于 SpEL 的动态数据权限控制，支持行级/列级权限 |

---

## 技术栈

### 后端技术

| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 17 | 基础编程语言 |
| Spring Boot | 3.2.5 | 应用框架 |
| MyBatis-Plus | Latest | ORM 框架 |
| MySQL | 8.0 | 关系型数据库 |
| Redis | 6.0 | 缓存中间件 |
| Flowable | 7.0.0 | 工作流引擎 |
| Sa-Token | Latest | 权限认证框架 |

### 前端技术

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.x | 渐进式 JavaScript 框架 |
| Vite | Latest | 下一代前端构建工具 |
| Element Plus | Latest | Vue 3 组件库 |
| Pinia | Latest | Vue 3 状态管理 |
| Vue Router | Latest | Vue 官方路由 |
| Axios | Latest | HTTP 客户端 |

---

## 快速开始

### 环境要求

- JDK 17（必须；JDK 21+ 可能因 Lombok 1.18.32 失败）
- MySQL 8.0+
- Redis 6.0+
- Node.js 18+
- Maven 3.6+

### 1. 克隆项目

```bash
git clone https://github.com/xyx11/platform.git
cd platform
```

### 2. 数据库初始化

```bash
# 建库即可；应用启动时 Flyway 会自动建表并写入最小种子数据
mysql -u root -p -e "CREATE DATABASE micro_platform DEFAULT CHARACTER SET utf8mb4;"
```

### 3. 修改配置

本地开发通过环境变量注入数据库密码（不要在仓库写明文）：

```bash
export DB_PASSWORD=your_password
```

或编辑未跟踪的 `mp-system/src/main/resources/application-local.yml`。数据库和 Redis：

```yaml
spring:
  datasource:
    dynamic:
      datasource:
        master:
          url: jdbc:mysql://localhost:3306/micro_platform?useSSL=false&serverTimezone=Asia/Shanghai
          username: root
          password: ${DB_PASSWORD:}
  data:
    redis:
      host: localhost
      port: 6379
      password: your_password
```

### 4. 构建并启动后端

```bash
# 编译打包；package 阶段会同时生成加密 JAR
mvn clean package -Dmaven.test.skip=true

# 启动加密后的模块化单体（认证已合并进 mp-system）
bash scripts/run-jar.sh mp-system/target/mp-system-0.15.0-encrypted.jar
```

加密后的 JAR 必须通过 `scripts/run-jar.sh`（内部会加 `-javaagent`）启动。
`mp-system/target/mp-system-0.15.0.jar` 是未加密的构建产物，仅用于本地调试，不要对外分发。
ClassFinal 只加密项目自身字节码，第三方依赖、接口签名和配置文件仍可见；它提高反编译门槛，
不能保证绝对无法还原。

### 5. 启动前端

```bash
cd mp-vue

# 安装依赖
npm install

# 启动开发服务器
npm run dev

# 访问 http://localhost:5173
```

### 6. 默认账号

- 用户名：`admin`
- 密码：`admin123`

> 旧库升级时 Flyway V2 不会覆盖已有密码；如需使用 `admin123`，请手动更新 `sys_user.password`。

---

## 模块说明

```
micro-platform/
├── mp-system/           # 模块化单体宿主（认证、用户、角色、菜单、工作流等）
├── mp-common/           # 公共模块
│   ├── mp-common-core/  # 核心工具类、注解、切面
│   ├── mp-common-redis/ # Redis 工具类
│   └── mp-common-security/ # 安全认证工具
├── mp-vue/              # Vue 3 前端项目
└── docs/                # VitePress 文档站点
```

### 模块详情

| 模块 | 说明 | 详细文档 |
|------|------|----------|
| mp-system | 系统管理核心功能 | [查看](mp-system/README.md) |
| mp-common-core | 通用工具类、注解、切面 | [查看](mp-common/mp-common-core/README.md) |

---

## 文档

### 📚 在线文档

- [项目简介](docs/guide/introduction.md)
- [快速开始](docs/guide/quickstart.md)
- [架构设计](docs/guide/architecture.md)
- [API 文档](docs/api/overview.md)
- [工作流指南](docs/guide/workflow/overview.md)

### 部署与安装

- [v0.15 发布说明](docs/RELEASE-v0.15.md)
- [v0.14 发布说明](docs/RELEASE-v0.14.md)
- [v0.13 发布说明](docs/RELEASE-v0.13.md)
- [v0.12 发布说明](docs/RELEASE-v0.12.md)
- [v0.11 发布说明](docs/RELEASE-v0.11.md)
- [v0.10 发布说明](docs/RELEASE-v0.10.md)
- [v0.9 发布说明](docs/RELEASE-v0.9.md)
- [v0.8 发布说明](docs/RELEASE-v0.8.md)
- [v0.7 发布说明](docs/RELEASE-v0.7.md)
- [私有化安装](docs/INSTALL.md)
- [运维手册](docs/OPERATIONS.md)
- [v0.6 发布说明](docs/RELEASE-v0.6.md)
- [v0.5 发布说明](docs/RELEASE-v0.5.md)
- [v0.4 发布说明](docs/RELEASE-v0.4.md)
- [v0.3 发布说明](docs/RELEASE-v0.3.md)
- [v0.2 发布说明](docs/RELEASE-v0.2.md)
- [v0.1 发布说明](docs/RELEASE-v0.1.md)
- [打包脚本](scripts/package.sh)

### 📖 VitePress 文档站点

```bash
cd docs
npm install
npm run docs:dev
# 访问 http://localhost:5173
```

---

## 项目截图

### 登录页面
简洁现代的登录界面，支持验证码校验。

### 工作台
![Dashboard](docs/public/dashboard.png)

### 用户管理
可视化的用户管理界面，支持批量操作和数据导出。

### 流程设计器
![Workflow Designer](docs/public/workflow-designer.png)

### 表单设计器
![Form Designer](docs/public/form-designer.png)

---

## 贡献指南

我们欢迎任何形式的贡献！

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/amazing-feature`)
3. 提交你的修改 (`git commit -m 'Add amazing feature'`)
4. 推送到分支 (`git push origin feature/amazing-feature`)
5. 提交 Pull Request

---

## 许可证

本项目基于 [MIT License](LICENSE) 开源协议。

---

## 联系方式

- GitHub: [@xyx11](https://github.com/xyx11)
- Email: [your-email@example.com]
- 问题反馈：[Issues](https://github.com/xyx11/platform/issues)

---

<div align="center">

**Micro Platform** • 让开发更简单

如果这个项目对你有帮助，请给一个 ⭐️ Star 支持一下！

</div>
