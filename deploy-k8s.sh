#!/bin/bash

echo "=== Kubernetes 工作流系统部署脚本 ==="

# 检查kubectl是否安装
if ! command -v kubectl &> /dev/null; then
    echo "错误: kubectl未安装，请先安装kubectl"
    exit 1
fi

# 检查集群连接
echo "检查Kubernetes集群连接..."
if ! kubectl cluster-info &> /dev/null; then
    echo "错误: 无法连接到Kubernetes集群"
    echo "请确保已配置好kubectl并连接到集群"
    exit 1
fi

echo "1. 创建命名空间..."
kubectl create namespace micro-platform || true

echo "2. 应用配置..."
kubectl apply -f k8s-deployment.yaml

echo "3. 等待部署完成..."
echo "检查MySQL部署状态..."
kubectl rollout status deployment/mysql-deployment -n micro-platform

echo "检查Redis部署状态..."
kubectl rollout status deployment/redis-deployment -n micro-platform

echo "检查系统服务部署状态..."
kubectl rollout status deployment/system-deployment -n micro-platform

echo "4. 查看部署状态..."
echo "Pods状态:"
kubectl get pods -n micro-platform

echo "Services状态:"
kubectl get services -n micro-platform

echo "5. 部署完成！"
echo "工作流系统已部署到Kubernetes集群"
echo ""
echo "访问地址:"
echo "  - 系统服务: http://micro-platform.example.com"
echo "  - 数据库: mysql-service:3306"
echo "  - Redis: redis-service:6379"
echo ""
echo "注意: 请根据实际环境修改Ingress配置和域名"

# 显示详细信息
echo "6. 详细信息:"
kubectl get all -n micro-platform