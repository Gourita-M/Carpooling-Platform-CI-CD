Two important principles are:
1. Defense in Depth: Multiple layers of security.
2. Principle of Least Privilege: Give users only the permissions they need.

1. Defense in Depth (Multiple Layers of Security)
   What is Defense in Depth?
   Defense in Depth is a security strategy that uses multiple layers of protection.

The idea is simple:

Never rely on a single security mechanism.

If one security layer fails, other layers should still protect the application.
Example: Your Carpooling Platform
Imagine you are protecting your Spring Boot REST API.

You can implement several security layers:








wiz.io


Layer	Security mechanism	Purpose
1. Network	Firewall	Block unauthorized network traffic
2. Communication	HTTPS/TLS	Encrypt communication
3. Authentication	Basic Auth / JWT	Verify user identity
4. Authorization	Spring Security roles	Control access to resources
5. Application	Input validation	Prevent invalid or malicious input
6. Database	Database permissions	Restrict database access
7. Passwords	BCrypt	Protect stored passwords

Practical example
A passenger tries to access:
DELETE /api/trips/15


Your application has several security layers:
1. HTTPS: Protects communication.
2. Authentication: Checks whether the user is logged in.
3. Authorization: Checks whether the user has the DRIVER role.
4. Business validation: Checks whether the driver owns the trip.
5. Database permissions: Restricts what the application can do in the database.
   Even if an attacker gets past one layer, other layers can prevent unauthorized actions.
   Why is it important?
- Reduces the impact of security failures.
- Makes attacks more difficult.
- Protects sensitive information.
- Prevents relying on one security mechanism.
- Improves overall application security.

2. Principle of Least Privilege (PoLP)
   What is Least Privilege?
   The Principle of Least Privilege means:

Give every user, application, or system only the minimum permissions necessary to perform its tasks.

Users should not have unnecessary permissions.
Example: Carpooling Platform
Imagine your platform has three roles:
Role	Permissions
PASSENGER	Search and book trips
DRIVER	Publish and manage their own trips
ADMIN	Manage users and platform resources

A PASSENGER should not be allowed to:
- Delete another user's trip.
- Manage application users.
- Modify administrator settings.
  A DRIVER should not automatically have ADMIN permissions.
  Spring Security implementation
  You can implement this principle using Spring Security.
  @Configuration
  @EnableMethodSecurity
  public class SecurityConfig {

  @Bean
  public SecurityFilterChain securityFilterChain(
  HttpSecurity http) throws Exception {

        return http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/trips/**")
                    .hasAnyRole("DRIVER", "PASSENGER")
                .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults())
            .build();
  }
  }


Here:
- Authentication endpoints are publicly accessible.
- Drivers and passengers can access trip endpoints.
- Only administrators can access admin endpoints.
- Other endpoints require authentication.
  Important: This example controls access by role, but it does not guarantee that a driver can only modify their own trips. You must also implement ownership checks.
  Ownership verification example
  Imagine a driver tries to update a trip.
  @PreAuthorize(
  "@tripSecurity.isOwner(authentication, #tripId)"
  )
  public void updateTrip(Long tripId, TripUpdateDTO dto) {
  // Update trip
  }


The security component checks whether the authenticated user owns the requested trip.

This prevents one driver from modifying another driver's trips.
Least Privilege beyond users
This principle also applies to:
- Database accounts.
- Application services.
- Docker containers.
- Operating system users.
- API keys and access tokens.
  For example, your Spring Boot application should not connect to PostgreSQL using the database superuser account. It should use a dedicated account with only the required permissions.

3. Defense in Depth vs. Least Privilege
   Defense in Depth	Least Privilege
   Multiple security layers	Minimum necessary permissions
   Protects against security failures	Limits what users can do
   Focuses on protection layers	Focuses on access control
   Example: HTTPS + Authentication + Authorization	Example: PASSENGER cannot delete trips

These principles complement each other.
- Defense in Depth protects your application through multiple security mechanisms.
- Least Privilege limits the damage if an account or component is compromised.

4. Real-World Scenario
   Imagine an attacker steals the credentials of a PASSENGER account.

What happens?

With Defense in Depth:
- HTTPS protects communication.
- Authentication verifies the stolen credentials.
- Authorization restricts access based on the PASSENGER role.
- Business validation prevents unauthorized operations.
  With Least Privilege:
- The compromised account cannot access ADMIN endpoints.
- It cannot manage other users.
- It cannot modify trips belonging to other drivers.
  The attacker may compromise one account, but that does not mean they control the entire application.

5. Best Practices
   Defense in Depth
- Always use HTTPS.
- Implement authentication and authorization.
- Validate user input.
- Protect sensitive database operations.
- Hash passwords using BCrypt or another appropriate password-hashing algorithm.
- Monitor suspicious activity.
- Keep dependencies updated.
  Least Privilege
- Assign permissions according to user roles.
- Avoid giving everyone ADMIN privileges.
- Verify resource ownership.
- Use dedicated database accounts.
- Restrict API access.
- Give services only the permissions they need.
- Review permissions regularly.