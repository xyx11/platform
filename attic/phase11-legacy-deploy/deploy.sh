#!/bin/bash

# 微服务部署脚本

echo "开始部署 micro-platform 项目..."

# 构建项目
echo "正在构建项目..."
mvn clean package -DskipTests

# 检查构建是否成功
if [ $? -eq 0 ]; then
    echo "项目构建成功"
    
    # 创建部署目录
    mkdir -p deploy
    
    # 复制JAR文件到部署目录
    cp target/*.jar deploy/
    
    echo "部署文件已准备就绪"
    echo "部署路径: $(pwd)/deploy"
else
    echo "项目构建失败"
    exit 1
fi

echo "部署完成"