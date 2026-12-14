1. What is Backend Security?
   Backend security refers to the mechanisms implemented on the server to protect an application's data, business logic, resources, and operations from unauthorized access and attacks.

In a REST API architecture, the backend is responsible for processing requests and communicating with the database.

The frontend is not a security boundary. The backend must enforce security independently.
Example: Carpooling Platform
Imagine your application has:
- React as the frontend.
- Spring Boot as the backend.
- PostgreSQL as the database.








opcito.com


A passenger uses the frontend to book a trip.

The frontend sends a request:
POST /api/bookings
Content-Type: application/json


The backend receives the request, checks the user's identity and permissions, validates the booking, and communicates with PostgreSQL.

The backend must not trust the frontend blindly.

2. Why Can't We Rely Only on Frontend Security?
   This is one of the most important concepts in web security.

Frontend code runs on the user's device. Users can inspect, modify, or bypass it.
Example
Imagine you have a button that only drivers can see:
{user.role === "DRIVER" && (
<button>Publish Trip</button>
)}


This hides the button from passengers.

But does it prevent a passenger from publishing a trip?

No!

A passenger can use tools such as:
- Postman.
- Burp Suite.
- Browser Developer Tools.
- cURL.
  They can directly send a request to your backend:
  POST /api/trips
  Authorization: Basic <credentials>
  Content-Type: application/json


Even if the frontend hides the button, the backend endpoint is still accessible unless the backend protects it.








cnblogs.com


The correct approach
The backend must independently verify:
1. Is the user authenticated?
2. Does the user have permission to perform this operation?
3. Does the user own the requested resource?
4. Is the request data valid?
5. Is the requested operation allowed by business rules?

3. What Should Backend Security Protect?
   There are several important areas.
   A. Authentication
   Authentication verifies the identity of the user.

For example, a passenger must log in before booking a trip.

Spring Security provides mechanisms such as:
- HTTP Basic Authentication.
- Form Login.
- JWT-based authentication.
- OAuth2.
  B. Authorization
  Authorization determines what an authenticated user can do.

Example:
Operation	PASSENGER	DRIVER	ADMIN
Search trips	Yes	Yes	Yes
Book trips	Yes	No	Yes
Publish trips	No	Yes	Yes
Manage users	No	No	Yes

Spring Security example:
.requestMatchers("/api/trips")
.hasRole("DRIVER")

.requestMatchers("/api/admin/**")
.hasRole("ADMIN")


C. Input Validation
The backend must validate incoming data.

Imagine a user sends:
{
"seats": -10,
"price": -500
}


Your backend should reject invalid values.

Spring Boot example:
public record TripRequestDTO(

    @NotNull
    @Min(1)
    Integer seats,

    @NotNull
    @DecimalMin("0.0")
    BigDecimal price

) {}


Controller:
@PostMapping
public ResponseEntity<?> createTrip(
@Valid @RequestBody TripRequestDTO dto) {

    return ResponseEntity.ok(tripService.create(dto));
}


D. Password Security
Passwords should never be stored as plain text.

Use a password-hashing algorithm such as BCrypt.
@Bean
public PasswordEncoder passwordEncoder() {
return new BCryptPasswordEncoder();
}


When registering a user:
user.setPassword(
passwordEncoder.encode(request.password())
);


When authenticating, Spring Security uses the configured password encoder to verify the submitted password against the stored hash.
E. Database Security
The backend must protect database operations.

Important practices:
- Use parameterized queries.
- Avoid building SQL queries through string concatenation.
- Use database accounts with limited permissions.
- Never expose database credentials to the frontend.
- Validate access to sensitive records.
  For example, a driver should only be able to update their own trips.
  if (!trip.getDriver().getId().equals(currentDriverId)) {
  throw new AccessDeniedException("Access denied");
  }



4. Common Attacks Against REST APIs
   Backend security helps protect against several attacks.
   Attack	Description	Protection
   Brute Force	Repeated password guessing	Rate limiting, MFA
   SQL Injection	Injecting malicious SQL	Parameterized queries
   Broken Access Control	Accessing unauthorized resources	Authorization and ownership checks
   XSS	Injecting malicious scripts	Output encoding and sanitization
   CSRF	Forging requests using an authenticated browser session	CSRF protection
   Session Hijacking	Stealing a session token	HTTPS and secure session management
   Data Exposure	Revealing sensitive information	DTOs and access controls

One important point: REST APIs must also protect against IDOR (Insecure Direct Object Reference), where an attacker changes an ID to access another user's resource.

Example:
GET /api/bookings/15


Changing 15 to 16 should not automatically allow access to another passenger's booking.

The backend must check ownership or other appropriate permissions.

5. How Spring Security Protects a REST API
   Spring Security provides a security framework that integrates into the Spring application request-processing pipeline.

A simplified request flow looks like this:
Client (React / Postman)
HTTP Request
Spring Security Filters
Intercept and process the request
Authentication
Verify the user's identity
Authorization
Check roles and permissions
Controller → Service → Repository
Process the authorized request
PostgreSQL Database
Read or write data

If authentication fails, the request normally receives 401 Unauthorized.

If authentication succeeds but authorization fails, the request normally receives 403 Forbidden.

6. Practical Example: Securing Your Carpooling Platform
   Imagine you want to implement the following requirements:
   Requirement	Security mechanism
   Users must log in	Authentication
   Only drivers can publish trips	Role-based authorization
   Drivers can modify only their own trips	Ownership verification
   Passwords must be protected	BCrypt
   Invalid trip data must be rejected	Jakarta Validation
   Communication must be encrypted	HTTPS
   Users cannot access other passengers' bookings	Resource-level authorization

This is how different security mechanisms work together to protect your application.

7. Best Practices for REST API Security
1. Always implement backend authentication.
2. Enforce authorization on protected endpoints.
3. Never trust frontend validation alone.
4. Hash passwords using BCrypt or another appropriate password-hashing algorithm.
5. Use HTTPS in production.
6. Validate all incoming requests.
7. Protect resources with ownership checks.
8. Avoid exposing sensitive information in API responses.
9. Implement rate limiting on sensitive endpoints.
10. Keep dependencies and security configurations updated.
11. Use least privilege for users and database accounts.
12. Log security-relevant events without logging passwords or tokens.