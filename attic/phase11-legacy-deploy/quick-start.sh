#!/bin/bash

echo "=== 微服务平台快速启动 ==="

# 创建日志目录
mkdir -p logs

echo "正在检查环境..."
echo "1. 检查 Java 环境..."
java -version 2>/dev/null || echo "Java 未安装或配置错误"

echo "2. 检查 Maven 环境..."
mvn -v 2>/dev/null || echo "Maven 未安装或配置错误"

echo "3. 检查 Redis 服务..."
if pgrep redis > /dev/null; then
    echo "Redis 服务运行中"
else
    echo "Redis 服务未运行，将使用默认配置"
fi

echo ""
echo "=== 开始启动系统 ==="

# 启动系统服务（不使用后台进程）
echo "正在启动系统服务 (mp-system)..."
cd /Users/xieyunxing/micro-platform/mp-system
echo "当前目录: $(pwd)"

# 使用 Maven 直接运行，避免打包问题
echo "使用 Maven 运行服务..."
timeout 20s mvn spring-boot:run -Dspring-boot.run.profiles=local

echo ""
echo "=== 启动完成 ==="
echo "如果看到启动成功信息，请访问 http://localhost:8082"
echo "如果看到数据库连接错误，请检查 MySQL 服务是否运行"