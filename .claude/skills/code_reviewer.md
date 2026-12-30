# Code Reviewer Skill (Ali Code Review Standard)

## Description
This skill performs code reviews following Alibaba's Java development specifications and best practices. It helps ensure code quality, maintainability, and adherence to enterprise standards.

## Capabilities
- Review Java code against Alibaba Java Coding Guidelines
- Check for proper naming conventions
- Verify exception handling patterns
- Ensure proper use of concurrency constructs
- Validate database access patterns
- Check for security vulnerabilities
- Review code documentation and comments

## Key Review Areas (Alibaba Standards)

### 1. Naming Conventions
- Class names use UpperCamelCase
- Method names use lowerCamelCase
- Constant names use UPPER_UNDERSCORE_CASE
- Package names use lower-case only

### 2. Exception Handling
- Use try-catch-finally properly
- Don't ignore exceptions
- Throw meaningful exception messages
- Use checked exceptions appropriately

### 3. Concurrency
- Proper use of synchronized blocks
- Thread-safe collections usage
- Avoiding race conditions
- Proper lock management

### 4. Database Access
- Use MyBatis-Plus properly
- Avoid N+1 query problems
- Use transactions appropriately
- Proper connection management

### 5. Security
- Input validation
- SQL injection prevention
- Proper authentication/authorization checks
- Secure configuration handling

## Usage Examples
- "Review this Java class against Alibaba standards"
- "Check for concurrency issues in this method"
- "Validate database access patterns in this service"
- "Ensure exception handling follows Alibaba guidelines"

## Review Process
1. Analyze code structure and conventions
2. Check adherence to naming standards
3. Validate exception handling practices
4. Verify security considerations
5. Assess performance and concurrency patterns
6. Ensure proper documentation