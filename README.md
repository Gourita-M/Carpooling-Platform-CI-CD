# Carpooling Platform - API REST sécurisée avec JWT

API REST Spring Boot de gestion d'une plateforme de covoiturage multi-étapes.
Elle permet aux conducteurs de publier des trajets avec des points d'arrêt, aux passagers
de rechercher des trajets et de réserver un segment entre deux points.

## État du projet

- API REST avec Spring Boot, Spring Data JPA et PostgreSQL
- Gestion des conducteurs, passagers, véhicules, trajets, points d'arrêt et réservations
- Spring Security, BCrypt et `Utilisateur` intégrés
- **Phase JWT en cours d'intégration**
- Remplacer l'authentification HTTP Basic par un filtre JWT
- Ajouter les endpoints de connexion et de rafraîchissement si nécessaire
- Ajouter les dépendances JJWT et les paramètres JWT

Cette documentation décrit la cible JWT. Elle ne doit pas être utilisée pour annoncer un
mécanisme JWT comme déjà implémenté tant que le filtre JWT et les classes associées ne sont
pas présents dans le code.

## Fonctionnalités métier

- Gestion des conducteurs et des passagers
- Gestion des véhicules associés à un conducteur
- Publication de trajets avec des points d'arrêt ordonnés
- Recherche de trajets par ville de départ, ville d'arrivée et date
- Réservation d'un segment entre deux points d'arrêt
- Calcul du prix à partir de la différence des prix du segment
- Contrôle de la disponibilité des places
- Finalisation et annulation des trajets
- Annulation des réservations selon les règles métier
- Persistance PostgreSQL avec JPA

## Architecture technique

```text
src/main/java/org/carpooling/platform
├── config/
│   └── SecurityConfig.java
├── controller/
├── dto/
│   ├── request/
│   └── response/
├── entity/
├── enums/
├── mapper/
├── repository/
├── security/                 # À créer pour JWT
│   ├── JwtService.java
│   └── JwtAuthenticationFilter.java
├── service/
│   └── impl/
├── exception/
└── CarpoolingPlatformApplication.java
```

### Technologies

- Java 17
- Spring Boot 4.1.2
- Spring Web MVC
- Spring Data JPA
- Spring Validation
- Spring Security
- JWT/JJWT
- BCrypt
- PostgreSQL
- Lombok
- MapStruct
- Maven

## Prérequis

- JDK 17 ou supérieur
- Maven 3.9 ou supérieur
- PostgreSQL
- Une base de données nommée `carpooling`
- Postman ou cURL

## Configuration PostgreSQL

Configurer la connexion dans `src/main/resources/application.properties` :

```properties
spring.application.name=CarpoolingPlatform
spring.datasource.url=jdbc:postgresql://localhost:5432/carpooling
spring.datasource.username=postgres
spring.datasource.password=<mot-de-passe-local>
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

Ne jamais publier un mot de passe PostgreSQL, une clé JWT ou un secret applicatif dans Git.
Utiliser des variables d'environnement ou un gestionnaire de secrets.

# Sécurisation avec JWT

## Objectif

La migration doit remplacer HTTP Basic par une authentification stateless basée sur des JWT :

- Création d'une entité `Utilisateur`
- Mot de passe haché avec BCrypt
- Rôle `DRIVER` ou `PASSENGER` attribué côté serveur
- Chargement des utilisateurs depuis PostgreSQL
- Endpoint de connexion retournant un access token JWT
- Filtre JWT lisant le header `Authorization: Bearer <token>`
- Pas de session HTTP côté serveur
- Protection des API métier selon le rôle
- CSRF désactivé pour une API REST stateless

Le client ne fournit jamais le rôle dans le corps de la requête.

## Modèle d'authentification

```text
Utilisateur
├── id
├── lastName
├── firstName
├── phone
├── email (unique)
├── password (haché BCrypt)
├── role (DRIVER ou PASSENGER)
├── conducteurId (optionnel)
└── passagerId (optionnel)
```

La relation doit relier l'utilisateur au profil conducteur ou passager correspondant.

## Dépendances Maven

Ajouter les bibliothèques JJWT au `pom.xml` :

```xml
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.6</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
```

Spring Security reste requis :

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```

## Configuration JWT

Exemple de propriétés :

```properties
app.jwt.secret=${JWT_SECRET}
app.jwt.expiration-ms=3600000
```

La clé doit être suffisamment longue pour l'algorithme HMAC utilisé et ne doit jamais être
committée. Pour une base de données persistante, privilégier des clés HS256 ou l'utilisation
d'une paire de clés RSA/EC.

## Configuration Spring Security

La configuration moderne utilise `SecurityFilterChain` et ne doit pas utiliser
`WebSecurityConfigurerAdapter` :

```java
@Bean
public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        JwtAuthenticationFilter jwtAuthenticationFilter,
        AuthenticationProvider authenticationProvider) throws Exception {

    http
        .csrf(csrf -> csrf.disable())
        .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authenticationProvider(authenticationProvider)
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/auth/**", "/swagger-ui/**", "/v3/api-docs/**")
                .permitAll()
            .requestMatchers("/api/passengers/**", "/api/bookings/**")
                .hasRole("PASSENGER")
            .requestMatchers("/api/drivers/**", "/api/trips/**", "/api/vehicles/**")
                .hasRole("DRIVER")
            .anyRequest().authenticated())
        .addFilterBefore(
            jwtAuthenticationFilter,
            UsernamePasswordAuthenticationFilter.class);

    return http.build();
}
```

Ne pas ajouter `.httpBasic(...)` dans la configuration finale JWT.

## BCrypt

```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

À l'inscription :

```java
String passwordHash = passwordEncoder.encode(rawPassword);
```

À la connexion :

```java
passwordEncoder.matches(rawPassword, storedPasswordHash);
```

BCrypt ajoute automatiquement un sel unique. Les mots de passe ne doivent jamais être
stockés ou renvoyés en clair.

# Inscription

Endpoint actuel prévu pour l'inscription :

```http
POST /api/auth/register
Content-Type: application/json

{
  "lastName": "Durand",
  "firstName": "Marie",
  "phone": "0600000001",
  "email": "marie@example.com",
  "password": "MotDePasse123!",
  "role": "DRIVER",
  "licenseNumber": "LIC-12345"
}
```

Les rôles autorisés sont `DRIVER` et `PASSENGER`. Le champ `licenseNumber` peut être
optionnel dans le contrat et ne doit être utilisé que pour un conducteur.

Règles d'inscription :

- Tous les champs obligatoires doivent être présents
- Email unique
- Mot de passe d'au moins 8 caractères
- Hachage BCrypt avant l'enregistrement
- Rôle affecté uniquement depuis une valeur autorisée du client
- Mot de passe absent de toute réponse API
- Email déjà utilisé : `409 Conflict`
- Champs manquants ou invalides : `400 Bad Request`
- Inscription réussie : `201 Created`

# Connexion et génération du JWT

Endpoint à ajouter :

```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "marie@example.com",
  "password": "MotDePasse123!"
}
```

Réponse attendue :

```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 3600
}
```

Le JWT doit contenir au minimum :

- `sub` : email de l'utilisateur
- `role` : rôle Spring Security
- `iat` : date d'émission
- `exp` : date d'expiration

À l'issue d'une connexion réussie :

1. Charger l'utilisateur par email
2. Vérifier le mot de passe avec BCrypt
3. Construire un `UsernamePasswordAuthenticationToken`
4. Générer le JWT signé
5. Retourner le token au client

# Routes publiques et protégées

## Routes publiques

- `POST /api/auth/register`
- `POST /api/auth/login`
- Swagger UI : `/swagger-ui/**`
- Documentation OpenAPI : `/v3/api-docs/**`

Les routes `/api/auth/**` peuvent rester publiques.

## Routes protégées

Toutes les routes suivantes exigent un JWT valide :

| Ressource | Préfixe | Rôle attendu |
|---|---|---|
| Conducteurs | `/api/drivers/**` | `DRIVER` |
| Passagers | `/api/passengers/**` | `PASSENGER` |
| Véhicules | `/api/vehicles/**` | `DRIVER` |
| Trajets | `/api/trips/**` | `DRIVER` |
| Réservations | `/api/bookings/**` | `PASSENGER` |

# Utilisation du Bearer Token

Format du header :

```text
Authorization: Bearer <jwt>
```

Exemple :

```bash
curl -i http://localhost:8080/api/drivers \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

Résultats attendus :

- JWT valide : accès autorisé selon le rôle
- JWT absent : `401 Unauthorized`
- JWT invalide ou expiré : `401 Unauthorized`
- JWT valide mais rôle insuffisant : `403 Forbidden`

# Flux JWT

```mermaid
sequenceDiagram
    participant Client
    participant Auth as AuthController
    participant AuthSvc as AuthService
    participant UDS as UserDetailsService
    participant JWT as JwtService
    participant Filter as JwtAuthenticationFilter
    participant DB as PostgreSQL
    participant EP as Contrôleur REST

    Client->>Auth: POST /api/auth/login
    Auth->>AuthSvc: login(email, password)
    AuthSvc->>UDS: loadUserByUsername(email)
    UDS->>DB: SELECT utilisateur
    DB-->>UDS: UserDetails
    UDS-->>AuthSvc: UserDetails
    AuthSvc->>JWT: generateToken(user)
    JWT-->>AuthSvc: JWT signé
    AuthSvc-->>Client: accessToken

    Client->>Filter: Authorization: Bearer <jwt>
    Filter->>JWT: validateToken(token)
    JWT-->>Filter: claims et email
    Filter->>UDS: loadUserByUsername(email)
    UDS->>DB: SELECT utilisateur
    DB-->>UDS: UserDetails
    Filter->>Filter: SecurityContextHolder
    Filter->>EP: Requête autorisée
```

# Architecture Spring Security JWT

## Composants principaux

| Composant | Rôle |
|---|---|
| `DelegatingFilterProxy` | Pont entre le conteneur servlet et Spring Security |
| `FilterChainProxy` | Sélectionne et exécute la chaîne de filtres |
| `SecurityFilterChain` | Configure les filtres, les règles et les mécanismes d'authentification |
| `JwtAuthenticationFilter` | Lit le Bearer Token et initialise l'authentification |
| `JwtService` | Génère, signe et valide les JWT |
| `AuthenticationManager` | Coordonne la tentative d'authentification |
| `AuthenticationProvider` | Vérifie les identifiants |
| `UserDetailsService` | Charge un compte utilisateur depuis PostgreSQL |
| `PasswordEncoder` | Hache les mots de passe et vérifie les hashs BCrypt |
| `SecurityContext` | Contient les informations d'authentification de la requête |
| `SecurityContextHolder` | Rend le contexte disponible au code applicatif |

## Pipeline JWT

```mermaid
flowchart LR
    C[Client] --> D[DelegatingFilterProxy]
    D --> F[FilterChainProxy]
    F --> J[JwtAuthenticationFilter]
    J -->|Aucun token| P[Règles publiques]
    J -->|Token présent| V[JwtService validation]
    V -->|Invalide| E401[401 Unauthorized]
    V -->|Valide| U[UserDetailsService]
    U --> DB[(PostgreSQL)]
    DB --> U
    U --> SC[SecurityContext]
    SC --> AR[Authorization Rules]
    AR -->|Autorisé| EP[Contrôleur REST]
    AR -->|Rôle insuffisant| E403[403 Forbidden]
```

## Rôle et autorité

- Une **authority** est une autorisation fine
- Un **role** est une authority préfixée par `ROLE_`
- Le rôle métier doit être `ROLE_DRIVER` ou `ROLE_PASSENGER`
- `hasRole("DRIVER")` vérifie `ROLE_DRIVER`
- `hasRole("PASSENGER")` vérifie `ROLE_PASSENGER`
- Les rôles du token doivent être vérifiés côté serveur

# Sécurité des JWT

## Bonnes pratiques

- Utiliser HTTPS en production
- Garder les JWT courts : 15 à 60 minutes pour un access token
- Ne jamais stocker de mot de passe ou de secret dans le payload JWT
- Valider la signature, l'expiration, l'émetteur et l'audience
- Refuser les algorithmes inattendus
- Ne jamais accepter un algorithme indiqué par le client
- Stocker les refresh tokens uniquement côté serveur ou dans un stockage sécurisé
- Révoquer les sessions sensibles si un refresh token est compromis
- Ne jamais placer le secret JWT dans les logs
- Ne pas utiliser les JWT comme stockage de données sensibles

## CSRF, CORS et sessions

### CSRF

Une API REST JWT stateless n'utilise pas automatiquement un cookie de session.
La désactivation du CSRF est adaptée tant que l'authentification repose sur le header
`Authorization: Bearer`.

### CORS

CORS doit définir explicitement les origines, méthodes et headers autorisés.
Les requêtes pré-volées utilisent `OPTIONS` pour vérifier les méthodes autorisées.
CORS ne remplace ni l'authentification ni l'autorisation.

### Sessions

La politique doit être `STATELESS` :

```java
.sessionManagement(session ->
    session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
```

Un JWT ne crée pas de session côté serveur : la validité de chaque requête est vérifiée
par le filtre JWT.

# Scénarios de test

| # | Scénario | Résultat attendu |
|---|---|---|
| 1 | Inscription valide d'un conducteur | `201`, mot de passe absent de la réponse |
| 2 | Inscription valide d'un passager | `201`, mot de passe absent de la réponse |
| 3 | Inscription avec un email déjà utilisé | `409 Conflict` |
| 4 | Champs obligatoires manquants | `400 Bad Request` |
| 5 | Mot de passe enregistré en base | Hash commençant par `$2a$`, `$2b$` ou `$2y$` |
| 6 | Connexion valide | `200`, JWT signé retourné |
| 7 | Connexion avec mot de passe incorrect | `401 Unauthorized` |
| 8 | Endpoint protégé sans JWT | `401 Unauthorized` |
| 9 | Endpoint protégé avec JWT valide | Accès selon le rôle |
| 10 | JWT expiré | `401 Unauthorized` |
| 11 | JWT avec rôle insuffisant | `403 Forbidden` |
| 12 | JWT avec signature invalide | `401 Unauthorized` |

## Tests unitaires attendus

Le service d'inscription et le service JWT doivent être testés avec JUnit 5 et Mockito :

- Email déjà utilisé
- Mot de passe haché avant sauvegarde
- Rôle conducteur attribué automatiquement
- Rôle passager attribué automatiquement
- Mot de passe absent de l'objet renvoyé
- Génération d'un JWT contenant email, rôle et expiration
- Validation d'un JWT valide
- Rejet d'un JWT expiré
- Rejet d'un JWT avec signature invalide
- Erreur métier traduite en réponse HTTP appropriée

# Tests avec cURL

Inscription :

```bash
curl -i -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "lastName":"Durand",
    "firstName":"Marie",
    "phone":"0600000001",
    "email":"marie@example.com",
    "password":"MotDePasse123!",
    "role":"DRIVER",
    "licenseNumber":"LIC-12345"
  }'
```

Connexion :

```bash
curl -i -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email":"marie@example.com",
    "password":"MotDePasse123!"
  }'
```

Appel protégé :

```bash
curl -i http://localhost:8080/api/drivers \
  -H "Authorization: Bearer <accessToken>"
```

Appel protégé sans JWT :

```bash
curl -i http://localhost:8080/api/drivers
```

# Vue d'ensemble des endpoints métier

## Conducteurs

- `GET /api/drivers/{id}`
- `GET /api/drivers`
- `GET /api/drivers/search?keyword={mot}`
- `PUT /api/drivers/{id}`
- `DELETE /api/drivers/{id}`

## Passagers

- `GET /api/passengers/{id}`
- `GET /api/passengers`
- `GET /api/passengers/search?email={email}`
- `PUT /api/passengers/{id}`
- `DELETE /api/passengers/{id}`
- `GET /api/passengers/{id}/bookings`

## Véhicules

- `POST /api/vehicles/{driverId}`
- `GET /api/vehicles/{id}`
- `GET /api/vehicles/driver/{driverId}`
- `PUT /api/vehicles/{id}`
- `DELETE /api/vehicles/{id}`

## Trajets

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

## Réservations

- `POST /api/bookings`
- `GET /api/bookings/{id}`
- `GET /api/bookings/passenger/{passengerId}`
- `PATCH /api/bookings/{id}/cancel?passengerId={passengerId}`
- `POST /api/bookings/calculate-price`

# Livrables de la phase JWT

- Implémentation du filtrage JWT
- Service de génération, signature et validation des JWT
- Endpoint de connexion
- Entité `Utilisateur` liée aux profils conducteur/passager
- Inscription conducteur et passager
- Documentation détaillée du pipeline Spring Security
- Schémas d'authentification et d'architecture
- Diagramme UML mis à jour
- Collection Postman
- Tests JUnit 5 / Mockito
- Projet Jira présenté lors de l'évaluation
- Lien GitHub vers le code complet

# Bonnes pratiques

- Ne jamais enregistrer un mot de passe en clair
- Ne jamais renvoyer le champ `password`
- Ne jamais placer des secrets dans les logs
- Hacher avec BCrypt avant la sauvegarde
- Utiliser HTTPS en production
- Utiliser des tokens courts avec expiration vérifiée
- Valider les champs côté API
- Vérifier l'unicité métier avant ou pendant l'inscription
- Séparer les responsabilités entre contrôleur, service, repository et sécurité
- Tester les erreurs `400`, `401`, `403`, `409` et les réponses `201`

# Licence

Projet à usage pédagogique et interne, sauf spécification contraire de l'organisation propriétaire.
# Carpooling-Platform-CI-CD
