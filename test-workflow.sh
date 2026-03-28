#!/bin/bash

echo "=== 工作流功能测试脚本 ==="
echo "此脚本用于测试系统的工作流功能"

# 检查Docker是否安装
if ! command -v docker &> /dev/null; then
    echo "错误: Docker未安装，请先安装Docker"
    exit 1
fi

if ! command -v docker-compose &> /dev/null; then
    echo "错误: Docker Compose未安装，请先安装Docker Compose"
    exit 1
fi

echo "1. 构建Docker镜像..."
# 构建系统服务镜像
# 注意：这里需要先将项目打包成jar文件
# 如果需要，可以在这里添加构建命令

echo "2. 启动测试环境..."
docker-compose up -d

echo "3. 等待服务启动..."
sleep 10

echo "4. 检查服务状态..."
docker-compose ps

echo "5. 测试工作流API..."
echo "测试流程定义列表接口:"
curl -X GET "http://localhost:8082/system/workflow/definition/list" 2>/dev/null | head -n 5

echo ""
echo "测试完成！"
echo "服务已启动，可以使用以下地址测试:"
echo "  - 系统服务: http://localhost:8082"
echo "  - 网关服务: http://localhost:8080"
echo "  - 数据库: mysql://localhost:3306/micro_platform"
echo "  - Redis: redis://localhost:6379"
echo "  - Nacos: http://localhost:8848"

echo ""
echo "注意: 由于当前环境限制，可能需要手动构建jar包并配置Docker镜像"