#!/bin/bash
# Documentation generation script for micro-platform

echo "Generating documentation for micro-platform..."

# Navigate to project root
cd /Users/xieyunxing/micro-platform

# Generate API documentation using Swagger/Knife4j
echo "Generating API documentation..."
mvn clean package -DskipTests

# Check if docs directory exists
if [ -d "docs" ]; then
    echo "Documentation directory found"
    cd docs
    if [ -f "package.json" ]; then
        echo "Building VitePress documentation..."
        npm install
        npm run docs:build
    fi
fi

echo "Documentation generation completed!"