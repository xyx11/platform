# Deploy Command

## Description
Deployment script for the micro-platform that builds and starts all necessary services.

## Usage
```bash
./deploy.sh
```

## Features
- Builds backend services using Maven
- Starts gateway, auth, and system services in proper order
- Provides clear status feedback during deployment

## Services Started
1. **Gateway Service** - API Gateway (mp-gateway)
2. **Auth Service** - Authentication service (mp-auth)
3. **System Service** - Core system management (mp-system)

## Requirements
- Maven 3.6+
- Java 17+
- Node.js 18+ (for frontend)