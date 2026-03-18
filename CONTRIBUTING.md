# 贡献指南

首先，感谢您考虑为 Micro Platform 做出贡献！

## 如何贡献

### 1. Fork 仓库

点击页面右上角的 "Fork" 按钮，将仓库复制到您的 GitHub 账号。

### 2. 克隆仓库

```bash
git clone https://github.com/your-username/platform.git
cd platform
```

### 3. 创建分支

```bash
# 切换到主分支并更新
git checkout main
git pull origin main

# 创建新分支
git checkout -b feature/your-feature-name
```

分支命名规范：
- `feature/xxx` - 新功能
- `bugfix/xxx` - Bug 修复
- `docs/xxx` - 文档更新
- `refactor/xxx` - 代码重构
- `test/xxx` - 测试相关

### 4. 进行修改

在相应的模块中进行代码修改，确保：
- 遵循项目的代码规范
- 添加必要的单元测试
- 更新相关文档

### 5. 提交代码

```bash
git add .
git commit -m "feat: 添加 xxx 功能"
```

提交信息格式遵循 [约定式提交](https://www.conventionalcommits.org/)：

| 类型 | 说明 |
|------|------|
| `feat` | 新功能 |
| `fix` | Bug 修复 |
| `docs` | 文档更新 |
| `style` | 代码格式（不影响代码运行） |
| `refactor` | 重构（既不是新功能也不是 Bug 修复） |
| `perf` | 性能优化 |
| `test` | 测试相关 |
| `chore` | 构建过程或辅助工具变动 |

### 6. 推送代码

```bash
git push origin feature/your-feature-name
```

### 7. 提交 Pull Request

在 GitHub 上进入您的仓库，点击 "Compare & pull request" 按钮。

PR 描述中请说明：
- 修改的目的
- 修改的内容
- 是否有相关的 Issue

## 开发环境设置

### 1. 安装依赖

```bash
# 安装 Java 17
brew install openjdk@17

# 安装 Maven
brew install maven

# 安装 Node.js
brew install node
```

### 2. 配置数据库

```bash
# 创建数据库
mysql -u root -p -e "CREATE DATABASE micro_platform DEFAULT CHARACTER SET utf8mb4;"

# 导入表结构
mysql -u root -p micro_platform < schema.sql
```

### 3. 启动服务

```bash
# 后端
mvn clean package -DskipTests
java -jar mp-gateway/target/mp-gateway-1.0.0.jar

# 前端
cd mp-vue
npm install
npm run dev
```

## 代码规范

### Java 代码规范

1. 遵循 [Google Java Style Guide](https://google.github.io/styleguide/javaguide.html)
2. 类名使用大驼峰命名
3. 方法名和变量名使用小驼峰命名
4. 常量名使用全大写，单词间用下划线分隔
5. 添加必要的注释

### 前端代码规范

1. 遵循 [Vue.js Style Guide](https://vuejs.org/style-guide/)
2. 组件名使用多词大驼峰命名
3. Props 名使用小驼峰命名
4. 事件处理函数使用 `handle` 前缀

## 测试

提交代码前请确保：

```bash
# 运行单元测试
mvn test

# 构建项目
mvn clean package -DskipTests

# 前端构建
cd mp-vue
npm run build
```

## 问题反馈

如果您发现了 Bug 或有功能建议，请提交 [Issue](https://github.com/xyx11/platform/issues)。

提交 Issue 时请说明：
- 问题描述
- 重现步骤
- 预期结果
- 实际结果
- 环境信息（操作系统、Java 版本、数据库版本等）

## 成为贡献者

成为贡献者后，您的名字将出现在项目文档的贡献者列表中。

感谢您的贡献！

---

## 相关资源

- [GitHub 帮助文档](https://help.github.com/)
- [如何参与开源项目](https://opensource.guide/how-to-contribute/)
- [约定式提交](https://www.conventionalcommits.org/)