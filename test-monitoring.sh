#!/bin/bash

echo "Testing monitoring configuration..."

# 检查Prometheus是否运行
echo "Checking Prometheus status..."
if docker ps | grep -q prometheus; then
    echo "✓ Prometheus is running"
else
    echo "✗ Prometheus is not running"
fi

# 检查Grafana是否运行
echo "Checking Grafana status..."
if docker ps | grep -q grafana; then
    echo "✓ Grafana is running"
else
    echo "✗ Grafana is not running"
fi

# 检查应用监控端点
echo "Testing application metrics endpoint..."
curl -f http://localhost:8082/actuator/prometheus > /dev/null 2>&1
if [ $? -eq 0 ]; then
    echo "✓ Application metrics endpoint is accessible"
else
    echo "✗ Application metrics endpoint is not accessible"
fi

echo "Monitoring configuration test completed."