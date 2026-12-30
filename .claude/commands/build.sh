#!/bin/bash
# Build script for micro-platform

echo "Starting build of micro-platform..."

# Navigate to project root
cd /Users/xieyunxing/micro-platform

# Clean and build backend services
echo "Building backend services..."
mvn clean package -DskipTests

if [ $? -eq 0 ]; then
    echo "Backend build successful"

    # Build frontend
    echo "Building frontend..."
    cd mp-vue
    npm install
    npm run build

    if [ $? -eq 0 ]; then
        echo "Frontend build successful"
        echo "Build completed successfully!"
    else
        echo "Frontend build failed"
        exit 1
    fi
else
    echo "Backend build failed"
    exit 1
fi