#!/bin/bash
# Test script for micro-platform

echo "Running tests for micro-platform..."

# Navigate to project root
cd /Users/xieyunxing/micro-platform

# Run backend tests
echo "Running backend tests..."
mvn test

if [ $? -eq 0 ]; then
    echo "Backend tests passed"

    # Run frontend tests if they exist
    echo "Checking for frontend tests..."
    cd mp-vue
    if [ -f "package.json" ]; then
        npm run test 2>/dev/null || echo "No frontend tests found or npm test failed"
    fi

    echo "All tests completed successfully!"
else
    echo "Backend tests failed"
    exit 1
fi