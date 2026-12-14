# Authentication vs. Authorization

The difference between **Authentication** and **Authorization** is
simple:

-   **Authentication:** Who are you?
-   **Authorization:** What are you allowed to do?

## 1. Authentication (Who are you?)

Authentication is the process of verifying a user's identity.

The system checks whether you are really the person you claim to be.

### Example

You want to log in to your Carpooling Platform:

1.  You enter your email.
2.  You enter your password.
3.  The backend verifies your credentials.
4.  If they are correct, you are authenticated.

In Spring Security, authentication is mainly handled by:

-   `AuthenticationManager`
-   `AuthenticationProvider`
-   `UserDetailsService`

## 2. Authorization (What are you allowed to do?)

Authorization determines what an authenticated user is allowed to access
or do.

### Example in your Carpooling Platform

  Role          Permissions
  ------------- -------------------------------
  `PASSENGER`   Search and book trips
  `DRIVER`      Publish and manage trips
  `ADMIN`       Manage users and the platform

A user can successfully log in but still be forbidden from accessing
certain features.

In Spring Security, authorization can be implemented using:

-   `hasRole("ADMIN")`
-   `hasAuthority("TRIP_CREATE")`
-   `@PreAuthorize("hasRole('DRIVER')")`

## 3. Comparison

  Authentication            Authorization
  ------------------------- ------------------------
  Who are you?              What can you do?
  Verifies identity         Verifies permissions
  Email and password        Roles and permissions
  Happens first             Follows authentication
  `AuthenticationManager`   `AuthorizationManager`

## 4. Spring Security Example

``` java
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        return http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers("/trips/**").hasRole("DRIVER")
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults())
            .build();
    }
}
```

### Explanation

-   `httpBasic()` enables HTTP Basic Authentication.
-   `authenticated()` requires the user to be logged in.
-   `hasRole("DRIVER")` requires the `DRIVER` role.
-   `permitAll()` allows access without authentication.

## 5. HTTP Status Codes

Imagine you are logged in to your Carpooling Platform with the role
`PASSENGER`.

You try to access:

``` http
POST /api/trips
```

The backend checks:

1.  **Authentication:** Are you logged in? Yes.
2.  **Authorization:** Do you have the `DRIVER` role? No.
3.  **Result:** `403 Forbidden`.

  HTTP Status          Meaning
  -------------------- ---------------------------------------------
  `200 OK`             Request successful
  `401 Unauthorized`   Authentication is missing or invalid
  `403 Forbidden`      Authenticated, but insufficient permissions

> **Important:** A `401` response means the request lacks valid
> authentication credentials. A `403` response means the server
> understood the request but refuses to authorize it.

## 6. Practical Exercise

You successfully log in to your Carpooling Platform with the role
`PASSENGER`.

You then try to delete a trip, an operation reserved for `DRIVER`.

**What HTTP status should the backend return?**

-   A. `200 OK`
-   B. `401 Unauthorized`
-   C. `403 Forbidden`
-   D. `404 Not Found`

**Correct answer: C --- `403 Forbidden`.**

The user is authenticated but does not have the required `DRIVER` role.

------------------------------------------------------------------------

## Key Takeaway

-   **Authentication = Identity verification.**
-   **Authorization = Permission verification.**

Authentication answers **"Who are you?"** while authorization answers
**"What are you allowed to do?"**
