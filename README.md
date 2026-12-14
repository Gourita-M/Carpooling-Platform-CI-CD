# Carpooling Platform

REST API for a carpooling platform built with Spring Boot. It supports driver and
passenger accounts, vehicles, multi-stop trips, seat reservations, JWT
authentication, and role-based authorization.

Payment functionality and CI/CD automation are now being added.

## Project status

| Area | Status |
|---|---|
| Spring Boot REST API | Implemented |
| PostgreSQL and Spring Data JPA | Implemented |
| Spring Security and BCrypt | Implemented |
| JWT access and refresh tokens | Implemented |
| Driver, passenger, vehicle, trip, and booking APIs | Implemented |
| Unit tests with JUnit 5 and Mockito | Implemented |
| Payment processing | In progress |
| CI/CD pipeline | In progress |

## Core features

- Registration and authentication for drivers and passengers
- JWT access tokens, refresh tokens, logout, and token revocation
- Role-based access for `DRIVER` and `PASSENGER`
- BCrypt password hashing
- Vehicle management for drivers
- Multi-stop trip publication and search
- Seat availability and trip completion/cancellation
- Segment reservation and automatic price calculation
- Booking cancellation and passenger booking history
- PostgreSQL persistence

## Payment functionality

Payment support is under development. It is not exposed as a complete feature yet.
The intended integration should provide:

- A payment endpoint linked to a booking
- Provider configuration through environment variables
- Payment status and transaction persistence
- Idempotency to prevent duplicate charges
- Secure webhook verification
- Refund or cancellation handling where supported
- No payment secrets or card data committed to Git

Do not enable a payment endpoint in production until provider credentials, webhook
validation, error handling, and payment tests have been completed.

## CI/CD

CI/CD is being prepared for Maven builds, automated tests, artifact generation,
and deployment. The repository does not yet contain a configured pipeline file
such as `.github/workflows/*.yml` or a Jenkins pipeline.

The target pipeline should:

1. Check out the source code
2. Use JDK 17
3. Run `./mvnw test`
4. Package the application
5. Archive or publish the WAR artifact
6. Deploy only when tests and configured quality checks pass
7. Use repository secrets for database and JWT/payment credentials

## Technology stack

- Java 17
- Spring Boot 4.1.2
- Spring Web MVC
- Spring Data JPA
- Spring Validation
- Spring Security
- JJWT 0.12.6
- BCrypt
- PostgreSQL
- Maven Wrapper
- Lombok
- MapStruct
- JUnit 5 and Mockito

## Project structure

```text
src/main/java/org/carpooling/platform
├── config/
├── controller/
├── dto/
├── entity/
├── enums/
├── exception/
├── mapper/
├── repository/
├── security/
│   ├── JwtAuthenticationFilter.java
│   └── SecurityConfig.java
└── service/
    └── impl/
```

## Prerequisites

- JDK 17 or later
- Maven 3.9 or later, or the included Maven Wrapper
- PostgreSQL
- A local PostgreSQL database

## Local configuration

Create or update `src/main/resources/application.properties` locally:

```properties
spring.application.name=CarpoolingPlatform

spring.datasource.url=jdbc:postgresql://localhost:5432/carpooling
spring.datasource.username=<database-user>
spring.datasource.password=<database-password>
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

jwt.secret=<base64-encoded-HMAC-secret>
```

The application also currently contains local JWT configuration in
`src/main/java/org/carpooling/platform/service/impl/JwtService.java`. Move the
signing secret to an environment-backed property before deployment.

Never commit database passwords, JWT signing keys, payment provider keys, or webhook
secrets. Use environment variables or the secret manager provided by the CI/CD
platform.

## Run locally

```bash
./mvnw clean test
./mvnw spring-boot:run
```

The API is available at `http://localhost:8080` by default.

Build a deployable WAR:

```bash
./mvnw clean package
```

The generated artifact is written to `target/platform-0.0.1-SNAPSHOT.war`.

## Authentication

### Register

```http
POST /api/auth/register
Content-Type: application/json

{
  "lastName": "Durand",
  "firstName": "Marie",
  "phone": "0600000001",
  "email": "marie@example.com",
  "password": "MotDePasse123!",
  "role": "PASSENGER",
  "licenseNumber": ""
}
```

Supported roles:

- `PASSENGER`
- `DRIVER`

### Login

```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "marie@example.com",
  "password": "MotDePasse123!"
}
```

The login response contains access and refresh tokens.

### Refresh

```http
POST /api/auth/refresh
Content-Type: application/json

{
  "refreshToken": "<refresh-token>"
}
```

### Logout

```http
POST /api/auth/logout
Authorization: Bearer <access-token>
Content-Type: application/json

{
  "refreshToken": "<refresh-token>"
}
```

Send the access token with protected requests:

```text
Authorization: Bearer <access-token>
```

## Authorization

| Resource | URL prefix | Required role |
|---|---|---|
| Passengers | `/api/passengers/**` | `PASSENGER` |
| Bookings | `/api/bookings/**` | `PASSENGER` |
| Drivers | `/api/drivers/**` | `DRIVER` |
| Vehicles | `/api/vehicles/**` | `DRIVER` |
| Trips | `/api/trips/**` | `DRIVER` |

Authentication endpoints are public under `/api/auth/**`.

## Main API endpoints

### Authentication

- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/refresh`
- `POST /api/auth/logout`

### Drivers

- `GET /api/drivers/{id}`
- `GET /api/drivers`
- `GET /api/drivers/search?keyword={keyword}`
- `PUT /api/drivers/{id}`
- `DELETE /api/drivers/{id}`

### Passengers

- `GET /api/passengers/{id}`
- `GET /api/passengers`
- `GET /api/passengers/search?email={email}`
- `PUT /api/passengers/{id}`
- `DELETE /api/passengers/{id}`
- `GET /api/passengers/{id}/bookings`

### Vehicles

- `POST /api/vehicles/{driverId}`
- `GET /api/vehicles/{id}`
- `GET /api/vehicles/driver/{driverId}`
- `PUT /api/vehicles/{id}`
- `DELETE /api/vehicles/{id}`

### Trips

- `POST /api/trips?driverId={driverId}`
- `GET /api/trips/{id}`
- `GET /api/trips`
- `GET /api/trips/driver/{driverId}`
- `GET /api/trips/search`
- `PUT /api/trips/{id}?driverId={driverId}`
- `PATCH /api/trips/{id}/complete?driverId={driverId}`
- `PATCH /api/trips/{id}/cancel?driverId={driverId}`
- `GET /api/trips/{id}/remaining-seats`
- `GET /api/trips/{id}/bookings`

### Bookings

- `POST /api/bookings`
- `GET /api/bookings/{id}`
- `GET /api/bookings/passenger/{passengerId}`
- `PATCH /api/bookings/{id}/cancel?passengerId={passengerId}`
- `GET /api/bookings/calculate-price`

## cURL examples

Register:

```bash
curl -i -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "lastName":"Durand",
    "firstName":"Marie",
    "phone":"0600000001",
    "email":"marie@example.com",
    "password":"MotDePasse123!",
    "role":"PASSENGER",
    "licenseNumber":""
  }'
```

Login:

```bash
curl -i -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"marie@example.com","password":"MotDePasse123!"}'
```

Call a protected endpoint:

```bash
curl -i http://localhost:8080/api/passengers \
  -H "Authorization: Bearer <access-token>"
```

## Testing

Run all tests:

```bash
./mvnw test
```

Run a specific test class:

```bash
./mvnw -Dtest=JwtServiceTest test
./mvnw -Dtest=AuthServiceTest test
./mvnw -Dtest=BookingServiceTest test
./mvnw -Dtest=TripServiceTest test
```

Existing test coverage includes authentication, JWT handling, trips, and
reservations. Payment tests and an automated CI workflow should be added with the
payment and pipeline implementations.

## Security notes

- Use HTTPS in production
- Keep access tokens short-lived
- Store refresh tokens securely
- Revoke compromised or logged-out tokens
- Never return password hashes or payment secrets
- Validate every role and booking ownership server-side
- Validate payment webhooks using the provider signature
- Configure CORS explicitly for browser clients
- Keep secrets outside source control

## License

Educational project. Add the organization-approved license if the project is
distributed publicly.
