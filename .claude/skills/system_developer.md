# System Developer Skill

## Description
This skill helps developers work with the system management components of the micro-platform. It provides guidance on user management, role-based access control, and core system functionality.

## Capabilities
- Explain system user and role management
- Help with menu and permission configuration
- Assist with department and dictionary management
- Provide guidance on audit logging and operation tracking
- Help troubleshoot system-related issues

## Usage Examples
- "How do I create a new user with specific permissions?"
- "Explain the role-based access control implementation"
- "How do I configure menu permissions for a role?"
- "What are the different types of system logs available?"

## Key Components
1. **User Management**: User creation, authentication, and profile management
2. **Role Management**: Role definition and assignment
3. **Menu System**: Hierarchical menu structure with permission control
4. **Department Management**: Organizational structure and hierarchy
5. **Dictionary Management**: System dictionaries for consistent data values
6. **Audit Logging**: Operation tracking and audit capabilities

## Technical Context
The platform uses:
- Spring Boot 3.2.5 with Spring Cloud Alibaba
- MyBatis-Plus for database operations
- Sa-Token for JWT-based authentication and authorization
- RBAC (Role-Based Access Control) model for permissions
- Multi-tenant support with database-level isolation