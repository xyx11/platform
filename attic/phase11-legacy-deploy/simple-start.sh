#!/bin/bash

echo "开始启动微服务平台..."

# 检查必要的服务
echo "检查 Redis 服务..."
if ! pgrep -f redis > /dev/null; then
    echo "Redis 未运行，尝试启动..."
    # 尝试启动 Redis（如果安装了）
    redis-server /opt/homebrew/etc/redis.conf 2>/dev/null || echo "请手动启动 Redis 服务"
else
    echo "Redis 已运行"
fi

# 检查 MySQL 服务
echo "检查 MySQL 服务..."
if ! pgrep -f mysql > /dev/null; then
    echo "MySQL 未运行，尝试启动..."
    # 尝试启动 MySQL（如果安装了）
    brew services start mysql 2>/dev/null || echo "请手动启动 MySQL 服务"
else
    echo "MySQL 已运行"
fi

# 创建日志目录
mkdir -p logs

# 启动系统服务 (mp-system)
echo "启动 mp-system 服务..."
cd /Users/xieyunxing/micro-platform
java -jar mp-system/target/mp-system-1.0.0.jar > logs/system.log 2>&1 &

echo "服务启动完成!"
echo "请使用浏览器访问 http://localhost:8082 查看系统"
echo ""
echo "日志文件位置:"
echo "  - 系统服务日志: logs/system.log"