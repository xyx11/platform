# Test Command

## Description
Testing script that runs all tests for the micro-platform project.

## Usage
```bash
./test.sh
```

## Features
- Runs backend unit and integration tests using Maven
- Checks for and executes frontend tests if they exist
- Provides detailed test results and status feedback

## Test Types
1. **Backend Tests**
   - Unit tests for services and controllers
   - Integration tests for database operations
   - API endpoint tests

2. **Frontend Tests**
   - Component tests (if configured)
   - Integration tests (if configured)

## Requirements
- Maven 3.6+
- Node.js 18+
- Java 17+