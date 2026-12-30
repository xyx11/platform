# Docs Command

## Description
Documentation generation script for the micro-platform project.

## Usage
```bash
./docs.sh
```

## Features
- Generates API documentation using Swagger/Knife4j
- Builds VitePress documentation if present
- Integrates with existing documentation structure

## Documentation Types
1. **API Documentation**
   - Generated from Spring Boot controllers
   - Uses Knife4j OpenAPI3 integration

2. **User Documentation**
   - VitePress documentation site
   - Project guides and tutorials

## Requirements
- Maven 3.6+
- Node.js 18+
- Existing documentation structure in `/docs` directory