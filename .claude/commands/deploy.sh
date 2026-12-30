#!/bin/bash
# Deploy script for micro-platform

echo "Starting deployment of micro-platform..."

# Build backend services
echo "Building backend services..."
cd /Users/xieyunxing/micro-platform
mvn clean package -DskipTests

# Check if build was successful
if [ $? -eq 0 ]; then
    echo "Backend build successful"
else
    echo "Backend build failed"
    exit 1
fi

# Start services in proper order
echo "Starting services..."

# Start gateway service
echo "Starting gateway service..."
java -jar mp-gateway/target/mp-gateway-1.0.0.jar &

# Start auth service
echo "Starting auth service..."
java -jar mp-auth/target/mp-auth-1.0.0.jar &

# Start system service
echo "Starting system service..."
java -jar mp-system/target/mp-system-1.0.0.jar &

echo "Deployment completed successfully!"