# Build Command

## Description
Build script that compiles the entire micro-platform project including both backend and frontend components.

## Usage
```bash
./build.sh
```

## Features
- Cleans and builds backend services using Maven
- Installs frontend dependencies and builds Vue application
- Provides comprehensive build status feedback

## Build Process
1. **Backend Build**
   - Clean previous builds
   - Compile Java sources
   - Package into JAR files

2. **Frontend Build**
   - Install npm dependencies
   - Build Vue application for production

## Requirements
- Maven 3.6+
- Node.js 18+
- Java 17+