#!/bin/bash

echo "=== 手动启动微服务平台 ==="

# 创建日志目录
mkdir -p logs

# 检查必要的服务
echo "检查环境..."
if ! command -v java &> /dev/null; then
    echo "错误: Java 未安装"
    exit 1
fi

if ! command -v node &> /dev/null; then
    echo "错误: Node.js 未安装"
    exit 1
fi

echo "环境检查通过"

# 启动系统服务 (mp-system)
echo "启动 mp-system 服务..."
cd /Users/xieyunxing/micro-platform/mp-system
if [ -f "target/mp-system-1.0.0.jar" ]; then
    java -jar target/mp-system-1.0.0.jar > ../../logs/system.log 2>&1 &
    echo "系统服务已启动"
else
    echo "警告: 系统服务JAR文件不存在，尝试构建..."
    cd ..
    mvn clean package -DskipTests -q
    cd mp-system
    if [ -f "target/mp-system-1.0.0.jar" ]; then
        java -jar target/mp-system-1.0.0.jar > ../../logs/system.log 2>&1 &
        echo "系统服务已启动"
    else
        echo "错误: 无法构建系统服务"
        exit 1
    fi
fi

# 启动认证服务 (mp-auth)
echo "启动 mp-auth 服务..."
cd /Users/xieyunxing/micro-platform/mp-auth
if [ -f "target/mp-auth-1.0.0.jar" ]; then
    java -jar target/mp-auth-1.0.0.jar > ../../logs/auth.log 2>&1 &
    echo "认证服务已启动"
else
    echo "警告: 认证服务JAR文件不存在，尝试构建..."
    cd ..
    mvn clean package -DskipTests -q
    cd mp-auth
    if [ -f "target/mp-auth-1.0.0.jar" ]; then
        java -jar target/mp-auth-1.0.0.jar > ../../logs/auth.log 2>&1 &
        echo "认证服务已启动"
    else
        echo "错误: 无法构建认证服务"
        exit 1
    fi
fi

# 启动网关服务 (mp-gateway)
echo "启动 mp-gateway 服务..."
cd /Users/xieyunxing/micro-platform/mp-gateway
if [ -f "target/mp-gateway-1.0.0.jar" ]; then
    java -jar target/mp-gateway-1.0.0.jar > ../../logs/gateway.log 2>&1 &
    echo "网关服务已启动"
else
    echo "警告: 网关服务JAR文件不存在，尝试构建..."
    cd ..
    mvn clean package -DskipTests -q
    cd mp-gateway
    if [ -f "target/mp-gateway-1.0.0.jar" ]; then
        java -jar target/mp-gateway-1.0.0.jar > ../../logs/gateway.log 2>&1 &
        echo "网关服务已启动"
    else
        echo "错误: 无法构建网关服务"
        exit 1
    fi
fi

# 启动前端应用
echo "启动前端应用..."
cd /Users/xieyunxing/micro-platform/mp-vue
if [ -f "package.json" ]; then
    npm install > ../../logs/vue.log 2>&1 &
    sleep 2
    npm run dev > ../../logs/vue.log 2>&1 &
    echo "前端应用已启动"
else
    echo "警告: 前端项目配置文件不存在"
fi

echo ""
echo "=== 所有服务启动完成 ==="
echo "请等待几秒钟后访问以下地址:"
echo "  - 系统管理: http://localhost:8082"
echo "  - 前端界面: http://localhost:5173"
echo "  - 默认账号: admin / admin123"
echo ""
echo "查看日志文件以获取详细信息:"
echo "  - 系统服务: logs/system.log"
echo "  - 认证服务: logs/auth.log"
echo "  - 网关服务: logs/gateway.log"
echo "  - 前端应用: logs/vue.log"