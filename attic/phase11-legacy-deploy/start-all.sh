382827#!/bin/bash

# 启动micro-platform所有服务

echo "正在启动micro-platform服务..."

# 启动网关服务
echo "启动网关服务..."
java -jar mp-gateway/target/mp-gateway-1.0.0.jar > gateway.log 2>&1 &

# 启动认证服务
echo "启动认证服务..."
java -jar mp-auth/target/mp-auth-1.0.0.jar > auth.log 2>&1 &

# 启动系统服务
echo "启动系统服务..."
java -jar mp-system/target/mp-system-1.0.0.jar > system.log 2>&1 &

echo "所有服务已启动"
echo "服务日志文件位置："
echo "  - 网关服务: gateway.log"
echo "  - 认证服务: auth.log"
echo "  - 系统服务: system.log"
