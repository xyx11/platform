#!/bin/bash

# 微平台启动脚本
# 请确保已安装以下组件：
# - Java 17+
# - Maven
# - MySQL
# - Redis
# - Nacos (可选，用于服务发现)

echo "开始启动微平台..."

# 启动Nacos（如果需要）
echo "启动Nacos服务..."
# 注意：这里需要根据实际安装路径调整
# nohup ./nacos/bin/startup.sh > /dev/null 2>&1 &

# 启动MySQL和Redis（假设已经运行）

# 编译项目
echo "编译项目..."
mvn clean package -DskipTests

if [ $? -ne 0 ]; then
    echo "项目编译失败！"
    exit 1
fi

# 启动网关服务
echo "启动网关服务..."
nohup java -jar mp-gateway/target/mp-gateway-0.15.0.jar > logs/mp-gateway.log 2>&1 &

# 等待网关启动
sleep 5

# 启动认证服务
echo "启动认证服务..."
nohup java -jar mp-auth/target/mp-auth-0.15.0.jar > logs/mp-auth.log 2>&1 &

# 等待认证服务启动
sleep 5

# 启动系统管理服务
echo "启动系统管理服务..."
nohup java -jar mp-system/target/mp-system-0.15.0.jar > logs/mp-system.log 2>&1 &

# 等待系统服务启动
sleep 5

# 启动代码生成器服务
echo "启动代码生成器服务..."
nohup java -jar mp-generator/target/mp-generator-0.15.0.jar > logs/mp-generator.log 2>&1 &

# 启动定时任务服务
echo "启动定时任务服务..."
nohup java -jar mp-job/target/mp-job-0.15.0.jar > logs/mp-job.log 2>&1 &

echo "微平台启动完成！"
echo "各服务日志可查看："
echo "  - 网关: tail -f logs/mp-gateway.log"
echo "  - 认证: tail -f logs/mp-auth.log"
echo "  - 系统管理: tail -f logs/mp-system.log"
echo "  - 代码生成器: tail -f logs/mp-generator.log"
echo "  - 定时任务: tail -f logs/mp-job.log"