# Claude Code for Micro Platform

This is the Claude Code configuration for the micro-platform project.

## Overview

This repository contains a comprehensive micro platform built using Spring Boot 3.2.5, Spring Cloud Alibaba, and other modern Java technologies.

## Key Features

| Feature | Description |
|---------|-------------|
| Delivery Model | Modular monolith + systemd/Nginx, with built-in install/upgrade/backup/restore scripts |
| Workflow Engine | Integrated Flowable, supports BPMN 2.0 process definition and form binding |
| Form Designer | Visual form design, supports multiple components and validation rules |
| Permission Management | Menu permissions, button permissions, RBAC, login audit, data permission control |
| Enterprise Login | LDAP/AD, OIDC, auto account creation/local fallback, password obfuscation |
| MFA | TOTP, one-time recovery codes, AES-GCM secret, admin reset |
| Password Lifecycle | Expiration forced change, history, complexity policies |
| Session Management | Online users, forced logout, SSO toggle |
| License | Offline RSA authorization, status query, reload |
| Operation Log | AOP-based operation log recording, supports custom operation types |
| Cache Management | Multi-level cache support, supports custom cache annotations |
| Rate Limiting & Circuit Breaker | Supports interface rate limiting, anti-repetition submission |
| Responsive Design | Supports PC and mobile, adaptive to different screen sizes |
| Data Permissions | Dynamic data permission control based on SpEL, supports row/column-level permissions |

## Architecture

### Backend Architecture

| Technology | Version | Description |
|------------|---------|-------------|
| Spring Boot | 3.2.5 | Application framework |
| Spring Cloud Alibaba | 2023.0.1.0 | Microservices suite |
| Sa-Token | 1.34.0 | Security authentication |
| MyBatis-Plus | 3.5.6 | Data access |
| Flowable | 7.0.0 | Workflow engine |
| Nacos | 2.2.x | Service discovery/configuration center |
| Redis | 6.0+ | Cache middleware |
| MySQL | 8.0+ | Relational database |
| Knife4j | 4.4.0 | API documentation |

### Frontend Architecture

| Technology | Version | Description |
|------------|---------|-------------|
| Vue | 3.4.x | Progressive framework (Composition API) |
| Vite | 5.x | Build tool |
| Element Plus | 2.5.x | UI component library |
| Vue Router | 4.x | Routing management |
| Pinia | 2.x | State management |
| Axios | 1.x | HTTP client |

## Modules

### Backend Modules

```
micro-platform/
├── mp-gateway/              # Gateway service
│   ├── filter/              # Filters (authentication, rate limiting, logging)
│   ├── config/              # Gateway configuration (CORS, routing)
│   └── GatewayApplication.java
│
├── mp-auth/                 # Authentication service
│   ├── controller/          # Login/logout interfaces
│   ├── service/             # Authentication logic
│   └── AuthApplication.java
│
├── mp-system/               # System management service
│   ├── controller/          # User, role, menu interfaces
│   ├── service/             # Business logic
│   ├── mapper/              # Data access
│   ├── entity/              # Entity classes
│   └── SystemApplication.java
│
├── mp-generator/            # Code generator
│   ├── controller/          # Generator interfaces
│   ├── service/             # Generation logic
│   ├── template/            # Code templates
│   └── GeneratorApplication.java
│
├── mp-job/                  # Scheduled task service
│   ├── controller/          # Task management interfaces
│   ├── service/             # Task scheduling
│   ├── task/                # Task executors
│   └── JobApplication.java
│
└── mp-common/               # Common modules
    ├── mp-common-core/      # Core utilities, annotations, aspects
    ├── mp-common-redis/     # Redis utilities
    ├── mp-common-security/  # Security authentication
    ├── mp-common-log/       # Logging utilities
    └── mp-common-swagger/   # Swagger configuration
```

### Frontend Modules

```
mp-vue/
├── src/
│   ├── api/                 # API interfaces
│   │   ├── system/          # System management API
│   │   ├── workflow/        # Workflow API
│   │   └── common/          # Common API
│   ├── assets/              # Resource files
│   ├── components/          # Public components
│   ├── layout/              # Layout components
│   ├── router/              # Route configuration
│   ├── stores/              # Pinia state management
│   ├── utils/               # Utility classes
│   └── views/               # Page components
├── package.json
└── vite.config.js
```

## Database Schema

### Database Tables

| Module | Table Name | Description |
|--------|------------|-------------|
| **System Module** | | |
| | sys_user | User table |
| | sys_role | Role table |
| | sys_menu | Menu table |
| | sys_dept | Department table |
| | sys_dict_type | Dictionary type table |
| | sys_dict_data | Dictionary data table |
| | sys_notice | Notice announcement table |
| | sys_operation_log | Operation log table |
| | sys_audit_log | Audit log table |
| **Workflow Module** | | |
| | act_* | Flowable engine tables |
| | workflow_form | Workflow form table |
| | workflow_form_binding | Form binding table |
| **Multi-tenant Module** | | |
| | sys_tenant | Tenant table |
| | sys_tenant_package | Tenant package table |
| **Scheduled Task Module** | | |
| | sys_job | Job table |
| | sys_job_log | Job log table |
| | qrtz_* | Quartz scheduling tables |
| **Data Permission Module** | | |
| | sys_data_permission_rule | Data permission rule table |

## Authentication Flow

```
User          Gateway          Auth          System
 │               │               │               │
 │  1.Login Request│               │               │
 │ ────────────> │               │               │
 │               │  2.Forward Request│               │
 │               │ ────────────> │               │
 │               │               │  3.Validate Credentials │
 │               │               │ ────────────> │
 │               │               │               │
 │               │               │  4.Return User Info │
 │               │               │ <─────────── │
 │               │               │               │
 │               │               │  5.Generate Token │
 │               │  6.Return Token │               │
 │ <─────────── │ <─────────── │               │
 │               │               │               │
 │  7.With Token  │               │               │
 │ ────────────> │               │               │
 │               │  8.Validate Token │               │
 │               │ ────────────> │               │
 │               │               │               │
 │               │  9.Token Valid │               │
 │               │ <─────────── │               │
 │               │               │               │
 │               │ 10.Forward Business Request                │
 │               │ ────────────────────────────> │
 │               │               │               │
 │               │               │ 11.Return Business Data │
 │               │ <─────────────────────────── │
 │ <─────────── │               │               │
```

## Cache Architecture

### Multi-level Cache Strategy

```
┌─────────────┐    ┌─────────────┐    ┌─────────────┐
│  Local Cache  │ ─> │  Redis Cache  │ ─> │   Database  │
│ (Caffeine)  │    │             │    │   (MySQL)   │
└─────────────┘    └─────────────┘    └─────────────┘
     O(1)              O(1)              O(logN)
   Nanosecond        Millisecond      Millisecond
```

### Cache Key Convention

| Data Type | Key Format | Example |
|-----------|------------|---------|
| User Info | `user:{userId}` | `user:1001` |
| Role Info | `role:{roleId}` | `role:1` |
| Menu Info | `menu:{menuId}` | `menu:100` |
| Dict Data | `dict:{dictType}` | `dict:user_sex` |
| Session Info | `session:{token}` | `session:abc123` |
| Permission Info | `permission:{userId}:{resource}` | `permission:1001:user_list` |

## Deployment Architecture

```
                    ┌─────────────┐
                    │   Nginx     │
                    │  Load Balancer│
                    └──────┬──────┘
                           │
            ┌──────────────┼──────────────┐
            │              │              │
    ┌───────▼───────┐ ┌───▼───────┐ ┌───▼───────┐
    │  Gateway-1    │ │Gateway-2  │ │Gateway-3  │
    └───────┬───────┘ └───┬───────┘ └───┬───────┘
            │             │             │
            └──────────────┼──────────────┘
                           │
            ┌──────────────┼──────────────┐
            │              │              │
    ┌───────▼───────┐ ┌───▼───────┐ ┌───▼───────┐
    │   Nacos-1     │ │  Redis    │ │   MySQL   │
    │   Nacos-2     │ │ Cluster   │ │  Master   │
    └───────────────┘ └───────────┘ │  Slave    │
                                    └───────────┘
```

## Security Architecture

### Security Protection System

| Layer | Function | Description |
|-------|----------|-------------|
| **Authentication Layer** | JWT Token Authentication | Based on Sa-Token authentication |
| | Session Management | Supports multi-terminal login, mutual exclusion login |
| | Single Sign-On (SSO) | Unified authentication center |
| **Authorization Layer** | RBAC Permission Model | User - Role - Menu |
| | Menu Permissions | Control menu access |
| | Button Permissions | Control operation buttons |
| | Data Permissions | Control data scope (row/column level) |
| **Protection Layer** | XSS Protection | Filter malicious scripts |
| | CSRF Protection | Prevent cross-site request forgery |
| | SQL Injection Protection | Prepared statements |
| | Interface Rate Limiting | Prevent malicious requests |
| | Anti-Repetition Submission | Idempotency control |
| **Audit Layer** | Operation Logs | Record user operations |
| | Login Logs | Record login information |
| | Audit Logs | Complete audit trace |

## Related Documentation

- [Quick Start](./docs/guide/quickstart.md)
- [Environment Configuration](./docs/guide/environment.md)
- [Module Description](./docs/guide/modules.md)
- [Development Standards](./docs/guide/development-standard.md)
- [Deployment Guide](./docs/guide/deploy.md)
- [Data Permission System Overview](./docs/guide/data-permission-overview.md)
- [Data Permission Architecture](./docs/guide/architecture-data-permission.md)