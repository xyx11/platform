#!/bin/bash

# 微平台启动脚本
# 请确保已安装以下组件：
# - Java 17+
# - Maven
# - MySQL (端口3306)
# - Redis (端口6379)

echo "开始启动微平台..."

# 检查必要的服务是否运行
echo "检查MySQL服务..."
if ! pgrep -f "mysqld" > /dev/null; then
    echo "请先启动MySQL服务"
    exit 1
fi

echo "检查Redis服务..."
if ! pgrep -f "redis-server" > /dev/null; then
    echo "请先启动Redis服务"
    exit 1
fi

# 创建日志目录
mkdir -p logs

# 编译项目
echo "编译项目..."
mvn clean package -DskipTests

if [ $? -ne 0 ]; then
    echo "项目编译失败！"
    exit 1
fi

# 启动系统管理服务（包含认证功能）
echo "启动系统管理服务 (端口: 8082)..."
nohup java -jar mp-system/target/mp-system-0.15.0.jar > logs/mp-system.log 2>&1 &

# 等待系统服务启动
sleep 5

# 启动网关服务
echo "启动网关服务 (端口: 8080)..."
nohup java -jar mp-gateway/target/mp-gateway-0.15.0.jar > logs/mp-gateway.log 2>&1 &

# 启动代码生成器服务（可选）
echo "启动代码生成器服务..."
nohup java -jar mp-generator/target/mp-generator-0.15.0.jar > logs/mp-generator.log 2>&1 &

# 启动定时任务服务（可选）
echo "启动定时任务服务..."
nohup java -jar mp-job/target/mp-job-0.15.0.jar > logs/mp-job.log 2>&1 &

echo "微平台启动完成！"
echo "各服务日志可查看："
echo "  - 系统管理: tail -f logs/mp-system.log"
echo "  - 网关: tail -f logs/mp-gateway.log"
echo "  - 代码生成器: tail -f logs/mp-generator.log"
echo "  - 定时任务: tail -f logs/mp-job.log"
echo ""
echo "访问地址："
echo "  - 前端开发环境: http://localhost:5173"
echo "  - API文档: http://localhost:8080/swagger-ui.html"