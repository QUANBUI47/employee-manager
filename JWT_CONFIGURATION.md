# JWT Authentication Configuration Guide

## Overview
JWT (JSON Web Token) authentication has been successfully configured for the Employee Manager application. This guide explains how to use the system.

## Architecture Components

### 1. **JwtTokenProvider** (`security/JwtTokenProvider.java`)
- Generates JWT tokens with 24-hour expiration
- Validates tokens and extracts claims
- Uses HS512 signing algorithm

### 2. **JwtAuthenticationFilter** (`security/JwtAuthenticationFilter.java`)
- Intercepts all requests and extracts Bearer tokens from Authorization header
- Validates tokens and sets authentication context

### 3. **JwtAuthenticationEntryPoint** (`security/JwtAuthenticationEntryPoint.java`)
- Handles authentication errors
- Returns JSON error responses

### 4. **SecurityConfig** (`config/SecurityConfig.java`)
- Configures Spring Security with JWT
- Sets up stateless session management
- Permits public endpoints: `/api/v1/auth/**`, `/health`, `/swagger-ui/**`
- Requires authentication for all other endpoints

### 5. **AuthService** (`service/AuthService.java`)
- Handles login and registration logic
- Updates last login timestamp
- Validates JWT tokens

## Database Setup

### MySQL Configuration
1. Create database:
```sql
CREATE DATABASE employee_manager;
```

2. Update `application.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/employee_manager?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=your_password
```

3. Hibernate will automatically create tables on startup

## API Endpoints

### 1. User Registration
**POST** `/api/v1/auth/register`

Request body:
```json
{
  "username": "john_doe",
  "email": "john@example.com",
  "password": "SecurePassword123!",
  "firstName": "John",
  "lastName": "Doe",
  "role": "USER"
}
```

Response (201 Created):
```json
{
  "message": "User registered successfully"
}
```

### 2. User Login
**POST** `/api/v1/auth/login`

Request body:
```json
{
  "username": "john_doe",
  "password": "SecurePassword123!"
}
```

Response (200 OK):
```json
{
  "accessToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400000,
  "userId": 1,
  "username": "john_doe",
  "email": "john@example.com",
  "firstName": "John",
  "lastName": "Doe"
}
```

### 3. Token Verification
**GET** `/api/v1/auth/verify`

Headers:
```
Authorization: Bearer <your_token_here>
```

Response (200 OK):
```json
{
  "message": "Token is valid for user: john_doe"
}
```

### 4. Protected Endpoint Example
**GET** `/api/v1/protected`

Headers:
```
Authorization: Bearer <your_token_here>
```

Response (200 OK):
```json
{
  "message": "Hello, john_doe!"
}
```

### 5. Health Check
**GET** `/api/v1/health`

No authentication required.

Response (200 OK):
```
Service is running
```

## How to Use JWT Tokens

### 1. After Login
- Copy the `accessToken` from login response
- Use it for all subsequent requests

### 2. In Request Headers
Add the token to the Authorization header:
```
Authorization: Bearer <access_token>
```

### 3. Token Expiration
- Default expiration: 24 hours (86400000 ms)
- Change in `application.properties`: `jwt.expiration=<milliseconds>`

## JWT Secret Configuration

### Security Best Practices
1. **Development**:
   - Current default secret is provided in `application.properties`
   - Suitable for local testing only

2. **Production**:
   - Generate a strong secret key (minimum 32 characters)
   - Use environment variables:
   ```properties
   jwt.secret=${JWT_SECRET:default_value}
   ```
   - Set environment variable:
   ```bash
   export JWT_SECRET="your_very_long_and_secure_secret_key_here"
   ```

3. **Generate Secure Secret**:
```java
import io.jsonwebtoken.security.Keys;
String secret = Base64.getEncoder().encodeToString(
    Keys.secretKeyFor(SignatureAlgorithm.HS512).getEncoded()
);
```

## Testing with cURL

### 1. Register User
```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "Test123!",
    "firstName": "Test",
    "lastName": "User",
    "role": "USER"
  }'
```

### 2. Login
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "Test123!"
  }'
```

### 3. Use Token
```bash
TOKEN="<your_token_from_login>"
curl -X GET http://localhost:8080/api/v1/protected \
  -H "Authorization: Bearer $TOKEN"
```

## Error Handling

### Common Errors

1. **401 Unauthorized - Invalid Credentials**
```json
{
  "status": 401,
  "error": "Bad credentials",
  "message": "Bad credentials",
  "path": "/api/v1/auth/login"
}
```

2. **401 Unauthorized - Invalid/Expired Token**
```json
{
  "status": 401,
  "error": "Unauthorized",
  "message": "Token has expired",
  "path": "/api/v1/protected"
}
```

3. **400 Bad Request - Duplicate Username**
```json
{
  "error": "Username is already taken"
}
```

## Adding Authorization to Other Endpoints

### 1. Using `@PreAuthorize`
```java
@GetMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<?> getAllUsers() {
    return ResponseEntity.ok(userService.getAllUsers());
}
```

### 2. Using `@SecuredEndpoint`
```java
@GetMapping("/manager/reports")
@Secured("ROLE_MANAGER")
public ResponseEntity<?> getReports() {
    // Only MANAGER and ADMIN can access
    return ResponseEntity.ok("Reports");
}
```

### 3. Using `Authentication` Object
```java
@GetMapping("/profile")
public ResponseEntity<?> getProfile(Authentication authentication) {
    String username = authentication.getName();
    return ResponseEntity.ok("Profile for: " + username);
}
```

## Configuration Properties

Update in `application.properties`:

```properties
# JWT Settings
jwt.secret=your_secure_secret_key
jwt.expiration=86400000  # 24 hours in milliseconds

# Database
spring.datasource.url=jdbc:mysql://localhost:3306/employee_manager
spring.datasource.username=root
spring.datasource.password=password

# Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

# Logging
logging.level.com.gms.employeemanager=DEBUG
logging.level.org.springframework.security=DEBUG
```

## Troubleshooting

### Issue: "User not found with username"
- Ensure user is registered first
- Check username spelling (case-sensitive)

### Issue: "Token has expired"
- Login again to get a new token
- Increase JWT expiration time if needed

### Issue: "JDBC URL is malformed"
- Check MySQL is running
- Verify database URL and credentials
- Ensure MySQL connector is in pom.xml

### Issue: "Hibernate tables not created"
- Ensure `spring.jpa.hibernate.ddl-auto=update`
- Check database permissions
- Check logs for SQL errors

## Next Steps

1. **Create User Controller**: Add endpoints for user management
2. **Add Employee Entity**: Create employee management features
3. **Add Role-Based Access**: Implement department-specific endpoints
4. **API Documentation**: Add Swagger/SpringDoc-OpenAPI
5. **Refresh Token**: Implement token refresh mechanism
6. **Audit Logging**: Add user action logging

## Files Created

✅ Entity: User.java, Role.java
✅ DTO: LoginRequestDto.java, LoginResponseDto.java, UserRegistrationDto.java
✅ Security: JwtTokenProvider.java, JwtAuthenticationFilter.java, JwtAuthenticationEntryPoint.java
✅ Repository: UserRepository.java
✅ Service: AuthService.java, UserService.java, CustomUserDetailsService.java
✅ Controller: AuthController.java, TestController.java
✅ Config: SecurityConfig.java
✅ Properties: application.properties (updated)

All components are ready for use! 🎉
