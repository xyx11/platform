#!/bin/bash

echo "开始启动微服务平台..."

# 创建日志目录
mkdir -p logs

# 启动系统服务 (mp-system)
echo "启动 mp-system 服务..."
nohup java -jar mp-system/target/mp-system-1.0.0.jar > logs/system.log 2>&1 &
SYSTEM_PID=$!

# 启动认证服务 (mp-auth)
echo "启动 mp-auth 服务..."
nohup java -jar mp-auth/target/mp-auth-1.0.0.jar > logs/auth.log 2>&1 &
AUTH_PID=$!

# 启动网关服务 (mp-gateway)
echo "启动 mp-gateway 服务..."
nohup java -jar mp-gateway/target/mp-gateway-1.0.0.jar > logs/gateway.log 2>&1 &
GATEWAY_PID=$!

# 启动前端
echo "启动前端应用..."
cd mp-vue
nohup npm run dev > ../logs/vue.log 2>&1 &
VUE_PID=$!
cd ..

echo "所有服务启动完成!"
echo "系统服务 PID: $SYSTEM_PID"
echo "认证服务 PID: $AUTH_PID"
echo "网关服务 PID: $GATEWAY_PID"
echo "前端应用 PID: $VUE_PID"

echo ""
echo "服务访问地址:"
echo "  - 网关: http://localhost:8080"
echo "  - 系统管理: http://localhost:8082"
echo "  - 认证服务: http://localhost:8081"
echo "  - 前端: http://localhost:5173"