# Common Web Attacks

Web applications can be targeted by different attacks. Understanding
these attacks helps developers build more secure applications.

This guide covers five common web attacks:

1.  Brute Force
2.  Cross-Site Scripting (XSS)
3.  Cross-Site Request Forgery (CSRF)
4.  Session Fixation
5.  Session Hijacking (Session Theft)

------------------------------------------------------------------------

## 1. Brute Force Attack

### What is it?

A brute force attack happens when an attacker repeatedly tries different
passwords until they find the correct one.

The attacker may use automated tools to test thousands or millions of
password combinations.

### Example

Imagine a login page:

``` text
Email: user@example.com
Password: ********
```

An attacker tries:

``` text
123456
password
admin123
qwerty
welcome123
```

If one password is correct, the attacker may gain access to the account.

### How to prevent it

-   **Rate limiting:** Limit the number of login attempts.
-   **Temporary account lockout:** Temporarily block login after
    repeated failures, with care to avoid denial-of-service abuse.
-   **Multi-factor authentication (MFA):** Require an additional
    verification step.
-   **Strong passwords:** Encourage long, unique passwords.
-   **Monitoring:** Detect unusual login activity.

### Spring Boot example: limiting login attempts

A rate limiter can restrict repeated requests to an authentication
endpoint. For example, use a library such as Bucket4j or implement a
suitable rate-limiting solution at the application gateway.

Conceptual example:

``` java
// Pseudocode: check a rate limiter before processing login.
if (!loginRateLimiter.tryConsume(userOrIpKey)) {
    throw new TooManyRequestsException();
}

return authenticationService.authenticate(request);
```

The rate limit should be applied carefully, often using both IP-based
and account-based signals. Avoid relying only on an IP address because
many legitimate users can share one.

------------------------------------------------------------------------

## 2. Cross-Site Scripting (XSS)

### What is it?

Cross-Site Scripting (XSS) is an attack where an attacker injects
malicious JavaScript into a web page viewed by other users.

The browser executes the injected script as part of the trusted website.

### Example

Imagine your application allows users to publish comments.

An attacker submits content containing:

``` html
<script>
    alert('Your account has been compromised!');
</script>
```

If the application inserts this content into a page without proper
protection, the browser may execute the script.

Depending on the vulnerability, XSS can be used to:

-   Modify page content.
-   Perform actions as the victim.
-   Capture information entered into forms.
-   Access data available to scripts in the page.

### Types of XSS

  -----------------------------------------------------------------------
  Type                                Description
  ----------------------------------- -----------------------------------
  Stored XSS                          Malicious content is saved by the
                                      application and shown to other
                                      users.

  Reflected XSS                       Malicious input is immediately
                                      included in a server response.

  DOM-based XSS                       Client-side JavaScript handles
                                      untrusted data in an unsafe way.
  -----------------------------------------------------------------------

### How to prevent it

-   **Output encoding:** Encode untrusted data for the context where it
    is displayed.
-   **Safe DOM APIs:** Prefer `textContent` over `innerHTML` for plain
    text.
-   **Input validation:** Validate data according to its expected
    format.
-   **Content Security Policy (CSP):** Restrict which scripts the
    browser can execute.
-   **Sanitization:** If users are allowed to submit HTML, use a trusted
    HTML sanitizer.

### JavaScript example

Unsafe:

``` javascript
element.innerHTML = userComment;
```

Safer when displaying plain text:

``` javascript
element.textContent = userComment;
```

The second example displays the content as text instead of interpreting
it as HTML.

------------------------------------------------------------------------

## 3. Cross-Site Request Forgery (CSRF)

### What is it?

CSRF is an attack that tricks an authenticated user's browser into
sending an unwanted request to a website where the user is already
logged in.

It commonly targets applications that authenticate users with
automatically attached cookies.

### Example

Imagine you are logged in to your banking application.

An attacker creates a malicious page that causes your browser to submit
a money-transfer request to the bank.

If the bank does not properly protect the request, your browser may send
the bank's authentication cookie automatically.

The bank could mistake the request for an action you intentionally
initiated.

### How to prevent it

-   **CSRF tokens:** Require a secret token for state-changing requests.
-   **SameSite cookies:** Configure cookies with an appropriate
    `SameSite` policy.
-   **Origin and Referer validation:** Check request origins where
    appropriate.
-   **Avoid state-changing GET requests:** Use methods such as POST,
    PUT, PATCH, or DELETE for state changes.

### Spring Security example

For a browser application that uses cookie-based authentication, Spring
Security provides CSRF protection.

``` java
@Bean
public SecurityFilterChain securityFilterChain(
        HttpSecurity http) throws Exception {

    return http
        .csrf(Customizer.withDefaults())
        .authorizeHttpRequests(auth -> auth
            .anyRequest().authenticated()
        )
        .build();
}
```

**Important:** Do not automatically disable CSRF in every application.
Whether CSRF protection is needed depends on how the application
authenticates requests. Stateless APIs using credentials explicitly
supplied in an Authorization header are generally less exposed to
traditional cookie-based CSRF, but the complete authentication design
must be considered.

------------------------------------------------------------------------

## 4. Session Fixation

### What is it?

Session fixation is an attack where an attacker makes a victim use a
session ID that the attacker already knows.

If the application keeps the same session ID after the victim logs in,
the attacker may be able to reuse that session ID to access the victim's
authenticated session.

### Example

1.  An attacker obtains or creates a session ID.
2.  The attacker tricks the victim into using that session ID.
3.  The victim logs in.
4.  The application does not change the session ID.
5.  The attacker reuses the known session ID.

### How to prevent it

-   **Regenerate the session ID after login.**
-   Use secure session-management mechanisms.
-   Configure session cookies with `HttpOnly`, `Secure`, and an
    appropriate `SameSite` attribute.
-   Invalidate sessions when users log out.

### Spring Security example

Spring Security protects against session fixation by changing the
session ID after authentication by default for typical servlet-based
session configurations.

You can configure the strategy explicitly:

``` java
@Bean
public SecurityFilterChain securityFilterChain(
        HttpSecurity http) throws Exception {

    return http
        .sessionManagement(session -> session
            .sessionFixation(fixation -> fixation.changeSessionId())
        )
        .authorizeHttpRequests(auth -> auth
            .anyRequest().authenticated()
        )
        .build();
}
```

------------------------------------------------------------------------

## 5. Session Hijacking (Session Theft)

### What is it?

Session hijacking happens when an attacker steals or obtains a valid
session ID or session token and uses it to impersonate the legitimate
user.

Unlike session fixation, where the attacker tries to make the victim use
a known session ID, session hijacking involves taking over an already
valid session.

### Example

1.  A user logs in to a website.
2.  The server creates a session and sends a session cookie to the
    browser.
3.  An attacker obtains that cookie.
4.  The attacker sends requests using the stolen cookie.
5.  The server may recognize the attacker as the authenticated user.

### How can session IDs be stolen?

-   Malware on the user's device.
-   Cross-Site Scripting (XSS).
-   Unsecured network connections.
-   Compromised browser extensions.
-   Leaked tokens or cookies.

### How to prevent it

-   **HTTPS:** Encrypt communication between browser and server.
-   **HttpOnly:** Prevent JavaScript from reading the session cookie.
-   **Secure:** Send the cookie only over HTTPS.
-   **SameSite:** Reduce certain cross-site cookie risks.
-   **Session expiration:** Expire inactive sessions.
-   **Logout:** Invalidate the server-side session.
-   **Session monitoring:** Detect suspicious session activity.

### Spring Boot example: secure session cookie

In `application.properties`:

``` properties
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.secure=true
server.servlet.session.cookie.same-site=lax
```

The `secure=true` setting requires HTTPS for the cookie to be sent by
browsers.

------------------------------------------------------------------------

## 6. Comparison of the Five Attacks

  -----------------------------------------------------------------------
  Attack                  Main idea               Main target
  ----------------------- ----------------------- -----------------------
  Brute Force             Repeatedly guess        User accounts
                          credentials             

  XSS                     Inject malicious        Users and their
                          scripts into pages      browsers

  CSRF                    Trick a browser into    Authenticated users
                          sending an unwanted     
                          request                 

  Session Fixation        Make a victim use an    Session management
                          attacker-known session  
                          ID                      

  Session Hijacking       Steal and reuse a valid Authenticated sessions
                          session ID or token     
  -----------------------------------------------------------------------

## 7. Quick Revision

Remember these simple definitions:

-   **Brute Force:** Guessing passwords repeatedly.
-   **XSS:** Injecting malicious JavaScript into a web page.
-   **CSRF:** Tricking a logged-in user's browser into performing an
    unwanted action.
-   **Session Fixation:** Forcing a victim to use a session ID known by
    the attacker.
-   **Session Hijacking:** Stealing and reusing someone else's valid
    session.

## 8. Practice Questions

### Question 1

An attacker tries thousands of passwords against a login page.

Which attack is this?

-   A. XSS
-   B. Brute Force
-   C. CSRF
-   D. Session Fixation

**Answer:** B --- Brute Force.

### Question 2

An attacker injects JavaScript into a comment that is displayed to other
users.

Which attack is this?

-   A. XSS
-   B. CSRF
-   C. Brute Force
-   D. Session Hijacking

**Answer:** A --- XSS.

### Question 3

A logged-in user visits a malicious website. That website causes the
user's browser to send an unwanted request to another application where
the user is authenticated.

Which attack is this?

-   A. Session Fixation
-   B. Brute Force
-   C. CSRF
-   D. XSS

**Answer:** C --- CSRF.

### Question 4

An attacker makes a victim use a session ID already known to the
attacker. The application does not change the ID after login.

Which attack is this?

-   A. Session Hijacking
-   B. Session Fixation
-   C. XSS
-   D. Brute Force

**Answer:** B --- Session Fixation.

### Question 5

An attacker steals a valid session cookie and uses it to impersonate the
user.

Which attack is this?

-   A. CSRF
-   B. XSS
-   C. Session Hijacking
-   D. Brute Force

**Answer:** C --- Session Hijacking.

------------------------------------------------------------------------

## Key Takeaway

Web security requires several layers of protection:

-   Protect accounts against password guessing.
-   Prevent malicious scripts from executing in users' browsers.
-   Protect state-changing requests against CSRF.
-   Regenerate session IDs after authentication.
-   Protect session cookies and tokens against theft.

No single security mechanism is sufficient. Use **Defense in Depth**:
combine multiple security controls to reduce the impact of an attack.
