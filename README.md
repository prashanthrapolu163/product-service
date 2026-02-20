# Products RESTful API

A production-ready **Spring Boot 3 / Java 21** RESTful API for managing Products and Items, featuring JWT authentication with refresh token rotation, role-based access control, OpenAPI documentation, Flyway migrations, and full Docker support.

---

## Table of Contents

1. [Overview](#1-overview)
2. [Tech Stack](#2-tech-stack)
3. [Architecture](#3-architecture)
   - [High-Level Diagram](#high-level-diagram)
   - [Package Structure](#package-structure)
   - [Layer Responsibilities](#layer-responsibilities)
   - [Request Lifecycle](#request-lifecycle)
   - [Security Architecture](#security-architecture)
   - [Data Model](#data-model)
   - [Key Design Decisions](#key-design-decisions)
4. [Prerequisites](#4-prerequisites)
5. [Quick Start with Docker](#5-quick-start-with-docker)
6. [Local Development Setup](#6-local-development-setup)
7. [Environment Variables](#7-environment-variables)
8. [Authentication Flow](#8-authentication-flow)
9. [API Reference](#9-api-reference)
   - [Auth Endpoints](#auth-endpoints)
   - [Product Endpoints](#product-endpoints)
   - [Item Endpoints](#item-endpoints)
   - [Pagination](#pagination)
   - [Response Envelope](#response-envelope)
   - [Error Responses](#error-responses)
10. [Security](#10-security)
11. [Testing](#11-testing)
12. [Database Schema & Migrations](#12-database-schema-migrations)
13. [Troubleshooting](#13-troubleshooting)

---

## 1. Overview

This API provides full CRUD operations for a **Product** resource and its nested **Item** sub-resource. It is designed around the following goals:

- **Resource-oriented REST** with consistent `/api/v1/` versioning
- **Stateless JWT authentication** — no server-side session state
- **Refresh token rotation** — every token refresh invalidates the old refresh token and issues a fresh pair, limiting the blast radius of token theft
- **Role-based authorization** — read access for `ROLE_USER`, write access restricted to `ROLE_ADMIN`
- **Standardized responses** — every endpoint returns the same JSON envelope shape, including paginated collections
- **Schema-managed migrations** via Flyway so the database schema is always reproducible and version-controlled

---

## 2. Tech Stack

| Concern            | Technology                                    | Version   |
|--------------------|-----------------------------------------------|-----------|
| Language           | Java                                          | 21        |
| Framework          | Spring Boot                                   | 3.2.x     |
| ORM / Persistence  | Spring Data JPA + Hibernate                   | 6.x       |
| Database           | PostgreSQL                                    | 16        |
| DB Migrations      | Flyway                                        | 9.x       |
| Security           | Spring Security                               | 6.x       |
| JWT Library        | jjwt (io.jsonwebtoken)                        | 0.12.3    |
| Validation         | Jakarta Bean Validation 3                     | —         |
| API Documentation  | SpringDoc OpenAPI / Swagger UI                | 2.3.0     |
| Build Tool         | Maven                                         | 3.9.x     |
| Containers         | Docker + Docker Compose                       | —         |
| Unit Testing       | JUnit 5 + Mockito                             | —         |
| Integration Tests  | Spring Boot Test + H2 in-memory               | —         |
| Utilities          | Lombok                                        | —         |

---

## 3. Architecture

### High-Level Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                          CLIENT                                  │
│              (Swagger UI / Postman / Frontend App)               │
└──────────────────────────────┬──────────────────────────────────┘
                               │  HTTPS  (JWT in Authorization header)
                               ▼
┌─────────────────────────────────────────────────────────────────┐
│                      SPRING BOOT API                             │
│                                                                  │
│  ┌─────────────────────────────────────────────────────────┐    │
│  │              Security Filter Chain                       │    │
│  │  CorsFilter → JwtAuthenticationFilter → AuthzFilter      │    │
│  └─────────────────────────────────────────────────────────┘    │
│                               │                                  │
│  ┌────────────────────────────▼────────────────────────────┐    │
│  │                   Controllers (@RestController)          │    │
│  │        AuthController          ProductController         │    │
│  └────────────────────────────┬────────────────────────────┘    │
│                               │                                  │
│  ┌────────────────────────────▼────────────────────────────┐    │
│  │                   Services (interfaces + impls)          │    │
│  │      AuthService    ProductService    ItemService        │    │
│  └────────────────────────────┬────────────────────────────┘    │
│                               │                                  │
│  ┌────────────────────────────▼────────────────────────────┐    │
│  │              Repositories (Spring Data JPA)              │    │
│  │   ProductRepo  ItemRepo  UserRepo  RoleRepo  TokenRepo   │    │
│  └────────────────────────────┬────────────────────────────┘    │
│                               │  JPA / Hibernate                 │
└───────────────────────────────┼─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│                      PostgreSQL 16                               │
│   product  |  item  |  users  |  roles  |  refresh_tokens        │
└─────────────────────────────────────────────────────────────────┘
```

---

### Package Structure

```
com.api.products/
│
├── ProductsApplication.java          ← Entry point (@SpringBootApplication, @EnableAsync)
│
├── config/
│   ├── AsyncConfig.java              ← ThreadPoolTaskExecutor for @Async methods
│   ├── OpenApiConfig.java            ← Swagger UI metadata + JWT security scheme
│   └── SecurityConfig.java           ← Filter chain, CORS, role-based auth rules
│
├── controller/
│   ├── AuthController.java           ← /api/v1/auth/** (register, login, refresh, logout)
│   └── ProductController.java        ← /api/v1/products/** (CRUD + nested items)
│
├── dto/
│   ├── request/
│   │   ├── LoginRequest.java         ← { username, password }
│   │   ├── RegisterRequest.java      ← { username, email, password }
│   │   ├── RefreshTokenRequest.java  ← { refreshToken }
│   │   ├── ProductRequest.java       ← { productName }
│   │   └── ItemRequest.java          ← { quantity }
│   └── response/
│       ├── ApiResponse.java          ← Generic envelope { success, message, data, timestamp }
│       ├── PagedResponse.java        ← Pagination wrapper { content, page, size, total... }
│       ├── AuthResponse.java         ← { accessToken, refreshToken, username, roles }
│       ├── ProductResponse.java      ← { id, productName, createdBy, createdOn, ... }
│       └── ItemResponse.java         ← { id, productId, quantity }
│
├── entity/
│   ├── Product.java                  ← @Entity, audit fields, @OneToMany items
│   ├── Item.java                     ← @Entity, @ManyToOne product
│   ├── User.java                     ← @Entity, credentials, @ManyToMany roles
│   ├── Role.java                     ← @Entity, name (ROLE_USER / ROLE_ADMIN)
│   └── RefreshToken.java             ← @Entity, token string, expiry, @OneToOne user
│
├── exception/
│   ├── ResourceNotFoundException.java    ← 404
│   ├── DuplicateResourceException.java   ← 409
│   ├── TokenException.java               ← 401
│   └── GlobalExceptionHandler.java       ← @RestControllerAdvice, maps all exceptions
│
├── repository/
│   ├── ProductRepository.java        ← findAll(Pageable), findByNameContaining...
│   ├── ItemRepository.java           ← findByProductId(Long, Pageable)
│   ├── UserRepository.java           ← findByUsername, existsByUsername/Email
│   ├── RoleRepository.java           ← findByName
│   └── RefreshTokenRepository.java   ← findByToken, deleteByUser
│
├── security/
│   ├── jwt/
│   │   ├── JwtUtils.java             ← generate / validate / parse JWT tokens
│   │   └── JwtAuthenticationFilter.java ← OncePerRequestFilter, reads Bearer header
│   └── service/
│       └── UserDetailsServiceImpl.java  ← loadUserByUsername → Spring Security UserDetails
│
└── service/
    ├── AuthService.java              ← interface
    ├── ProductService.java           ← interface
    ├── ItemService.java              ← interface
    └── impl/
        ├── AuthServiceImpl.java      ← register, login, refresh (rotation), logout
        ├── ProductServiceImpl.java   ← CRUD, paginated search
        └── ItemServiceImpl.java      ← CRUD, validates item ↔ product ownership
```

---

### Layer Responsibilities

```
┌──────────────────────────────────────────────────────────┐
│  Controller Layer                                         │
│  • Maps HTTP verbs + URL paths to Java methods            │
│  • Deserialises JSON request bodies via @RequestBody      │
│  • Runs Jakarta Validation via @Valid                     │
│  • Extracts the authenticated principal via               │
│    @AuthenticationPrincipal                               │
│  • Returns ResponseEntity<ApiResponse<T>>                 │
│  • No business logic lives here                           │
└──────────────────────────────────────────────────────────┘
                          │  calls
                          ▼
┌──────────────────────────────────────────────────────────┐
│  Service Layer                                            │
│  • All business logic and validation rules                │
│  • Orchestrates calls to one or more repositories         │
│  • Maps entities ↔ DTOs (no entities escape this layer)  │
│  • Throws typed exceptions on business rule violations    │
│  • @Transactional boundaries defined here                 │
└──────────────────────────────────────────────────────────┘
                          │  calls
                          ▼
┌──────────────────────────────────────────────────────────┐
│  Repository Layer                                         │
│  • Spring Data JPA interfaces, zero-boilerplate CRUD      │
│  • Custom derived query methods where needed              │
│  • No business logic — pure data access                   │
└──────────────────────────────────────────────────────────┘
                          │  SQL via Hibernate
                          ▼
┌──────────────────────────────────────────────────────────┐
│  Database                                                 │
│  • PostgreSQL 16                                          │
│  • Schema managed by Flyway migrations                    │
│  • Indexes on all foreign keys and filter columns         │
└──────────────────────────────────────────────────────────┘
```

**Key rule:** JPA entities never cross the service boundary into controllers or response DTOs. Only DTO classes are returned from service methods, which prevents unintentional lazy-loading issues and accidental exposure of internal fields (e.g., password hashes).

---

### Request Lifecycle

The journey of a typical authenticated request — `PUT /api/v1/products/5`:

```
1.  Client sends HTTP request with header:
       Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...

2.  CorsFilter
    └── Checks CORS headers; handles preflight OPTIONS requests

3.  JwtAuthenticationFilter (OncePerRequestFilter)
    ├── Extracts token from "Bearer " prefix
    ├── Calls JwtUtils.isTokenValid(token)      → checks signature & expiry
    ├── Calls JwtUtils.extractUsername(token)   → reads "sub" claim
    ├── Loads UserDetails via UserDetailsServiceImpl
    ├── Creates UsernamePasswordAuthenticationToken
    └── Stores it in SecurityContextHolder

4.  Spring Security AuthorizationFilter
    ├── Reads SecurityContext for granted authorities
    └── Checks: does user have ROLE_ADMIN for PUT /products/**?
        └── If not → 403 Forbidden (skips steps 5–10)

5.  DispatcherServlet routes to ProductController.updateProduct()

6.  @Valid triggers Jakarta Bean Validation on ProductRequest
    └── If invalid → MethodArgumentNotValidException
                   → GlobalExceptionHandler → 400 Bad Request

7.  ProductController calls ProductService.updateProduct(id, request, username)

8.  ProductServiceImpl
    ├── productRepository.findById(id)
    │   └── If not found → ResourceNotFoundException → 404
    ├── Mutates entity: productName, modifiedBy, modifiedOn
    ├── productRepository.save(entity)
    └── Maps entity → ProductResponse DTO → returns to controller

9.  ProductController wraps in ApiResponse.success(...)
    └── Returns ResponseEntity<ApiResponse<ProductResponse>> 200 OK

10. Client receives:
    {
      "success": true,
      "message": "Product updated successfully",
      "data": { "id": 5, "productName": "...", "modifiedBy": "admin", ... },
      "timestamp": "2025-02-20T10:30:00"
    }
```

---

### Security Architecture

#### JWT Access Token

```
Header:  { "alg": "HS256" }
Payload: { "sub": "alice", "iat": 1700000000, "exp": 1700000900 }
                                                       ↑ 15 min
Signature: HMAC-SHA256(base64(header) + "." + base64(payload), SECRET_KEY)
```

The token is **stateless** — the server never stores it. Validity is proven mathematically by the signature, and expiry is enforced via the `exp` claim.

#### Refresh Token Rotation

```
Login ──────────────────► Issue access_token_1 + refresh_token_1
                                                      │
                                          Stored in: refresh_tokens table
                                                      │
access_token_1 expires after 15 min                   │
                                                      │
POST /auth/refresh-token ─────────────────────────────┘
  { "refreshToken": "refresh_token_1" }
        │
        ▼
  1. Look up refresh_token_1 in DB → found
  2. Check expiry_date            → not expired
  3. DELETE refresh_token_1       ← rotation: old token immediately invalidated
  4. INSERT refresh_token_2
  5. Generate access_token_2
        │
        ▼
  Return { accessToken: access_token_2, refreshToken: refresh_token_2 }
```

If a stolen refresh token is replayed, the second call will fail with 401 because the token was already deleted on the first (legitimate) refresh.

#### Role-Based Authorization Matrix

| Endpoint                          | ROLE_USER | ROLE_ADMIN |
|-----------------------------------|:---------:|:----------:|
| `GET /products`                   | ✅        | ✅         |
| `GET /products/{id}`              | ✅        | ✅         |
| `GET /products/{id}/items`        | ✅        | ✅         |
| `POST /products`                  | ❌        | ✅         |
| `PUT /products/{id}`              | ❌        | ✅         |
| `DELETE /products/{id}`           | ❌        | ✅         |
| `POST /products/{id}/items`       | ❌        | ✅         |
| `PUT /products/{id}/items/{id}`   | ❌        | ✅         |
| `DELETE /products/{id}/items/{id}`| ❌        | ✅         |
| `POST /auth/**`                   | Public    | Public     |

---

### Data Model

```
┌──────────────────────┐        ┌───────────────────┐
│       product        │        │       item         │
├──────────────────────┤        ├───────────────────┤
│ id          BIGSERIAL│◄───┐   │ id       BIGSERIAL │
│ product_name VARCHAR │    │   │ product_id  BIGINT │──► FK → product.id
│ created_by  VARCHAR  │    └───│ quantity    INT    │
│ created_on  TIMESTAMP│        └───────────────────┘
│ modified_by VARCHAR  │
│ modified_on TIMESTAMP│
└──────────────────────┘

┌──────────────────────┐        ┌──────────────────┐
│       users          │        │      roles        │
├──────────────────────┤        ├──────────────────┤
│ id          BIGSERIAL│        │ id   SERIAL       │
│ username    VARCHAR  │        │ name VARCHAR      │
│ email       VARCHAR  │        │  (ROLE_USER,      │
│ password    VARCHAR  │        │   ROLE_ADMIN)     │
│ enabled     BOOLEAN  │        └──────────────────┘
│ created_on  TIMESTAMP│              ▲
└──────────┬───────────┘              │ M:M via user_roles junction table
           └──────────────────────────┘

┌───────────────────────────┐
│       refresh_tokens      │
├───────────────────────────┤
│ id          BIGSERIAL     │
│ token       VARCHAR(512)  │── UNIQUE INDEX
│ user_id     BIGINT        │──► FK → users.id
│ expiry_date TIMESTAMP     │
└───────────────────────────┘
```

**Cascade behaviour:** Deleting a `product` automatically deletes all its `item` rows — enforced at both the database level (`ON DELETE CASCADE`) and the JPA level (`CascadeType.ALL` + `orphanRemoval = true`).

---

### Key Design Decisions

**DTOs at every boundary.** JPA entities never leave the service layer. This avoids N+1 lazy-loading serialization surprises and prevents internal fields (e.g., password hashes) from accidentally appearing in API responses.

**Interface-based services.** Each service is declared as a Java interface (`ProductService`) with a separate concrete implementation (`ProductServiceImpl`). This makes the service layer trivially mockable in unit tests with Mockito and allows future swapping of implementations without touching the controller.

**Flyway for migrations.** All DDL lives in versioned SQL scripts under `src/main/resources/db/migration/`. The schema is fully reproducible on any fresh database, and migration history is tracked in Flyway's internal `flyway_schema_history` table. Tests disable Flyway and use JPA `create-drop` instead.

**Typed exceptions + GlobalExceptionHandler.** Rather than scattering `try/catch` or returning error codes from services, the codebase throws typed exceptions (`ResourceNotFoundException`, `DuplicateResourceException`, `TokenException`). A single `@RestControllerAdvice` class maps each exception type to the correct HTTP status and standardized JSON envelope.

**Paginated responses by default.** All collection endpoints return `PagedResponse<T>`, which wraps Spring's `Page<T>` metadata (page number, size, total elements, total pages, isLast flag). There is no unbounded list endpoint; clients are always given the tools to paginate.

**One session per user.** On login or token refresh, the previous refresh token is always deleted first (`refreshTokenRepository.deleteByUser(user)`), enforcing a single active session per account.

**`@EnableAsync` with a named executor.** The application is wired for non-blocking processing. Any service method can be annotated `@Async("taskExecutor")` to run on the configured thread pool (core: 5, max: 20, queue capacity: 100) without blocking the HTTP request thread.

---

## 4. Prerequisites

| Requirement       | Minimum Version | Notes                                            |
|-------------------|-----------------|--------------------------------------------------|
| Java (JDK)        | 21              | Must be a JDK, not just a JRE                    |
| Maven             | 3.9             | Or use `./mvnw` wrapper if added to the project  |
| PostgreSQL        | 14              | Local dev only; Docker handles this in containers |
| Docker            | 24              | Required only for the containerised quick start  |
| Docker Compose    | 2.20            | Required only for the containerised quick start  |

---

## 5. Quick Start with Docker

The fastest way to get everything running. Docker Compose starts both the API and a PostgreSQL database with a single command.

```bash
# 1. Clone the repository
git clone https://github.com/your-org/products-api.git
cd products-api

# 2. Create your environment file from the template
cp .env.example .env
```

Edit `.env` with your credentials:

```dotenv
DB_USERNAME=postgres
DB_PASSWORD=my_strong_password
JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
```

```bash
# 3. Build the Docker image and start all services
docker compose up -d

# 4. Watch the startup logs (optional — Ctrl+C to detach)
docker compose logs -f api

# 5. Confirm the API is healthy
curl http://localhost:8080/actuator/health
# → {"status":"UP"}

# 6. Open the interactive Swagger UI in your browser
open http://localhost:8080/swagger-ui.html
```

#### Useful Docker Compose Commands

```bash
# Stop containers, preserve the database volume
docker compose down

# Stop containers AND delete the database volume (full reset)
docker compose down -v

# Rebuild the API image after a code change
docker compose up -d --build api

# Stream logs from just the API service
docker compose logs -f api

# Open a psql shell inside the running database container
docker compose exec db psql -U postgres productsdb
```

---

## 6. Local Development Setup

Use this path to run the Spring Boot app directly on your machine — useful for faster iteration with hot reload.

### Step 1 — Install Java 21

```bash
# Using SDKMAN (recommended — manages multiple JDK versions)
sdk install java 21.0.2-tem

# Or on macOS with Homebrew
brew install openjdk@21

# Verify
java -version
# openjdk version "21.0.x" ...
```

### Step 2 — Create the PostgreSQL database

```bash
psql -U postgres -c "CREATE DATABASE productsdb;"
```

### Step 3 — Configure environment variables

```bash
# macOS / Linux — add to ~/.zshrc or ~/.bashrc for persistence
export DB_USERNAME=postgres
export DB_PASSWORD=your_local_password
export JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970

# Windows PowerShell
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "your_local_password"
$env:JWT_SECRET  = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970"
```

### Step 4 — Run the application

```bash
mvn spring-boot:run
```

The application starts on `http://localhost:8080`. On first run, Flyway will detect no prior migrations and execute `V1__initial_schema.sql`, creating all tables and seeding the default roles automatically.

### Step 5 — Verify startup

```bash
curl http://localhost:8080/actuator/health
# → {"status":"UP"}

# Open Swagger UI
open http://localhost:8080/swagger-ui.html
```

---

## 7. Environment Variables

| Variable                 | Required | Default (dev only)      | Description                                                    |
|--------------------------|----------|-------------------------|----------------------------------------------------------------|
| `DB_USERNAME`            | Yes      | `postgres`              | PostgreSQL username                                            |
| `DB_PASSWORD`            | Yes      | `postgres`              | PostgreSQL password                                            |
| `JWT_SECRET`             | Yes      | *(see .env.example)*    | 64 hex chars (32-byte HMAC-SHA256 key). **Rotate in production.** |
| `SPRING_PROFILES_ACTIVE` | No       | `default`               | Set to `test` to activate H2 in-memory database for tests      |

> **Security note:** Never commit `.env` to version control. The `.env.example` file (which contains no real secrets) is the only secrets-adjacent file that should be committed.

To generate a cryptographically secure `JWT_SECRET`:

```bash
openssl rand -hex 32
# Example output: a3f1c2e4b5d67890a1b2c3d4e5f67890a1b2c3d4e5f678901a2b3c4d5e6f7890
```

---

## 8. Authentication Flow

### Register a new user

```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "username": "alice",
  "email":    "alice@example.com",
  "password": "secret123"
}
```

Response `201 Created`:
```json
{
  "success": true,
  "message": "User registered successfully",
  "data": {
    "accessToken":  "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "550e8400-e29b-41d4-a716-446655440000",
    "tokenType":    "Bearer",
    "username":     "alice",
    "roles":        ["ROLE_USER"]
  },
  "timestamp": "2025-02-20T10:00:00"
}
```

All new registrations receive `ROLE_USER`. Admin accounts must be provisioned by directly assigning `ROLE_ADMIN` in the `user_roles` table or via a seeding script.

---

### Login

```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "username": "alice",
  "password": "secret123"
}
```

---

### Use the access token

Include the access token in the `Authorization` header for every protected request:

```http
GET /api/v1/products
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

Access tokens expire after **15 minutes**.

---

### Refresh the access token

When the access token expires, exchange the refresh token for a new pair without re-entering credentials:

```http
POST /api/v1/auth/refresh-token
Content-Type: application/json

{
  "refreshToken": "550e8400-e29b-41d4-a716-446655440000"
}
```

Response `200 OK`:
```json
{
  "data": {
    "accessToken":  "eyJhbGciOiJIUzI1NiJ9... (new)",
    "refreshToken": "6ba7b810-9dad-11d1-80b4-00c04fd430c8 (new)"
  }
}
```

The old refresh token is **immediately invalidated** (token rotation). Refresh tokens expire after **7 days**.

---

### Logout

```http
POST /api/v1/auth/logout
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

Deletes the user's refresh token from the database. The access token is short-lived and expires naturally.

---

## 9. API Reference

### Base URL

```
http://localhost:8080/api/v1
```

Full interactive documentation is available at `http://localhost:8080/swagger-ui.html` once the application is running.

---

### Auth Endpoints

| Method | Path                  | Auth Required | Description                                |
|--------|-----------------------|---------------|--------------------------------------------|
| POST   | `/auth/register`      | No            | Register a new user account                |
| POST   | `/auth/login`         | No            | Authenticate and receive token pair        |
| POST   | `/auth/refresh-token` | No            | Rotate refresh token, get new access token |
| POST   | `/auth/logout`        | Yes (Bearer)  | Invalidate current refresh token           |

---

### Product Endpoints

| Method | Path              | Role Required | Description                               |
|--------|-------------------|---------------|-------------------------------------------|
| GET    | `/products`       | USER          | Paginated list of products (+ name search)|
| GET    | `/products/{id}`  | USER          | Get a single product by ID                |
| POST   | `/products`       | ADMIN         | Create a new product                      |
| PUT    | `/products/{id}`  | ADMIN         | Update an existing product's name         |
| DELETE | `/products/{id}`  | ADMIN         | Delete product and cascade-delete items   |

**GET /products with filters:**
```
GET /api/v1/products?page=0&size=5&sortBy=productName&dir=asc&search=widget
```

**POST /products request body:**
```json
{ "productName": "Blue Widget" }
```

**POST /products response `201 Created`:**
```json
{
  "success": true,
  "message": "Product created successfully",
  "data": {
    "id":           42,
    "productName":  "Blue Widget",
    "createdBy":    "admin",
    "createdOn":    "2025-02-20T10:00:00",
    "modifiedBy":   null,
    "modifiedOn":   null
  },
  "timestamp": "2025-02-20T10:00:00"
}
```

---

### Item Endpoints

Item endpoints are nested under their parent product to express the ownership relationship.

| Method | Path                            | Role Required | Description                           |
|--------|---------------------------------|---------------|---------------------------------------|
| GET    | `/products/{id}/items`          | USER          | Paginated list of items for a product |
| POST   | `/products/{id}/items`          | ADMIN         | Add a new item to a product           |
| PUT    | `/products/{id}/items/{itemId}` | ADMIN         | Update an item's quantity             |
| DELETE | `/products/{id}/items/{itemId}` | ADMIN         | Remove an item from a product         |

**POST /products/{id}/items request body:**
```json
{ "quantity": 150 }
```

---

### Pagination

All collection endpoints support these query parameters:

| Parameter | Type    | Default | Description                                     |
|-----------|---------|---------|-------------------------------------------------|
| `page`    | integer | `0`     | Zero-based page number                          |
| `size`    | integer | `10`    | Records per page                                |
| `sortBy`  | string  | `id`    | Field name to sort by                           |
| `dir`     | string  | `asc`   | Sort direction: `asc` or `desc`                 |
| `search`  | string  | —       | *(Products only)* Partial, case-insensitive name filter |

**Paginated response shape:**
```json
{
  "success": true,
  "data": {
    "content":       [ { "id": 1, ... }, { "id": 2, ... } ],
    "pageNumber":    0,
    "pageSize":      10,
    "totalElements": 47,
    "totalPages":    5,
    "last":          false
  }
}
```

---

### Response Envelope

Every endpoint — success or failure — returns the same top-level structure:

```json
{
  "success":   true,
  "message":   "Operation successful",
  "data":      { ... },
  "timestamp": "2025-02-20T10:30:00"
}
```

`data` is `null` on delete operations and on error responses that carry no payload.

---

### Error Responses

| HTTP Status | Trigger                                        | Example `message`                              |
|-------------|------------------------------------------------|------------------------------------------------|
| 400         | Jakarta Validation failure                     | See field-level map in `data`                  |
| 401         | Missing/invalid JWT or expired refresh token   | `"Invalid username or password"`               |
| 403         | Valid JWT but insufficient role                | `"Access denied: insufficient permissions"`    |
| 404         | Resource does not exist                        | `"Product not found with id: '99'"`            |
| 409         | Duplicate username or email on registration    | `"Username 'alice' is already taken"`          |
| 500         | Unhandled server error                         | `"An unexpected error occurred"`               |

**Validation error (400) — field-level detail:**
```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "productName": "Product name must not be blank",
    "quantity":    "Quantity must be zero or greater"
  },
  "timestamp": "2025-02-20T10:30:00"
}
```

---

## 10. Security

### JWT Token Security

- Tokens are signed with **HMAC-SHA256**. A tampered payload will fail signature verification.
- The signing key is 32 bytes (256 bits), derived from `JWT_SECRET`.
- Access tokens expire in **15 minutes** to limit exposure window if intercepted.
- The server never stores access tokens — there is no token blacklist needed for normal expiry.

### Refresh Token Security

- Stored in the database as a UUID string with an expiry timestamp.
- **Token rotation** on every refresh: the old token is deleted before the new one is issued. A replayed stolen token will fail after the legitimate user's next refresh.
- Refresh tokens expire in **7 days**.
- Logout explicitly deletes the refresh token from the database, invalidating the session immediately.

### Password Security

- Passwords are hashed with **BCrypt** (strength factor 10) before storage.
- Plain-text passwords are never stored or logged anywhere in the application.

### Input Validation

- All request bodies are validated by Jakarta Bean Validation (`@Valid`) before reaching the service layer.
- Constraints (`@NotBlank`, `@Size`, `@Min`, `@Email`) are declared on DTO fields.
- Validation failures return structured per-field error messages as shown in the error response section.

### CORS Configuration

CORS is configured in `SecurityConfig.corsConfigurationSource()`. For local development, all origins are permitted with a wildcard. **Before deploying to production**, restrict this:

```java
// SecurityConfig.java — replace the wildcard:
config.setAllowedOriginPatterns(List.of("https://yourapp.example.com"));
```

### HTTPS

HTTPS should be enforced at the infrastructure level (reverse proxy or load balancer — e.g., nginx, AWS ALB). The application sets `server.forward-headers-strategy=framework` so that `X-Forwarded-*` headers from the proxy are correctly trusted for URL construction and redirect generation.

---

## 11. Testing

### Test Strategy

The project uses three levels of testing, balancing speed against confidence:

```
Fast ◄───────────────────────────────────────► Slow
     Unit Tests        Controller Tests        Integration Tests
     (Mockito only,    (WebMvcTest, mocked      (Full Spring context,
      no Spring)        services, no DB)         H2 in-memory DB)
```

### Unit Tests

Mockito stubs all repository calls, so no database or Spring context is needed. Tests run in milliseconds and verify:

- Correct delegation to repository methods
- Entity → DTO mapping accuracy
- Exception throwing on not-found / conflict scenarios

```bash
mvn test -Dtest="ProductServiceTest,ItemServiceTest"
```

### Controller Tests

`@WebMvcTest` loads only the web layer (controllers, filters, serialization). All services and security components are `@MockBean`. Verifies:

- Correct HTTP status codes per scenario
- Request body validation triggering 400 responses
- JSON response field structure

```bash
mvn test -Dtest="ProductControllerTest"
```

### Integration Tests

`@SpringBootTest` + `@AutoConfigureMockMvc` boots the full application context. The `test` profile activates `application-test.properties`, which switches to H2 in-memory and disables Flyway (JPA `create-drop` handles the schema).

Tests are ordered with `@TestMethodOrder` to simulate a realistic user journey:

```
1.  Admin login          → store JWT
2.  User login           → store JWT
3.  Create product       → store product ID
4.  List products
5.  Get product by ID
6.  Update product
7.  User attempts write  → expect 403
8.  Delete product
9.  Get deleted product  → expect 404
10. Unauthenticated GET  → expect 401
```

```bash
mvn test -Dtest="ProductIntegrationTest"
```

### Run Everything

```bash
# All tests
mvn test

# Full build including tests
mvn verify
```

### Test Coverage Summary

| Class                    | Type             | What It Covers                              |
|--------------------------|------------------|---------------------------------------------|
| `ProductServiceTest`     | Unit             | All 5 CRUD methods, not-found branches      |
| `ItemServiceTest`        | Unit             | All 4 CRUD methods, ownership validation    |
| `ProductControllerTest`  | Controller (MVC) | HTTP status codes, validation, JSON shape   |
| `ProductIntegrationTest` | Integration      | Full request/response cycle, auth, roles    |

---

## 12. Database Schema & Migrations

Schema is managed by **Flyway**. Migration files live in `src/main/resources/db/migration/` and follow the naming convention:

```
V{version}__{description}.sql
```

On application startup, Flyway connects, reads the `flyway_schema_history` table, and executes any pending scripts in version order.

### Current Migrations

| Version | File                      | Description                                        |
|---------|---------------------------|----------------------------------------------------|
| V1      | `V1__initial_schema.sql`  | Creates all 6 tables, adds indexes, seeds roles    |

### Adding a New Migration

Create the next version file — **never edit an already-applied file**:

```sql
-- src/main/resources/db/migration/V2__add_product_description.sql
ALTER TABLE product ADD COLUMN description TEXT;
```

Flyway will detect and apply it automatically on the next startup.

### Indexes

| Index Name               | Table            | Column(s)      | Purpose                              |
|--------------------------|------------------|----------------|--------------------------------------|
| `idx_product_name`       | `product`        | `product_name` | Fast search / filter by name         |
| `idx_product_created_on` | `product`        | `created_on`   | Fast date-range queries              |
| `idx_item_product_id`    | `item`           | `product_id`   | Fast item lookup by parent product   |
| `idx_refresh_token`      | `refresh_tokens` | `token`        | Fast token lookup on every refresh   |
| `idx_users_username`     | `users`          | `username`     | Fast login lookup                    |

---

## 13. Troubleshooting

### Application won't start — "Connection refused" to database

In local development, confirm PostgreSQL is running:

```bash
# macOS (Homebrew)
brew services list | grep postgresql
brew services start postgresql@16

# Linux (systemd)
sudo systemctl status postgresql
sudo systemctl start postgresql
```

In Docker, the `depends_on: condition: service_healthy` setting waits for the database healthcheck before starting the API. If it still fails, check the database container logs:

```bash
docker compose logs db
```

---

### `Flyway migration failed: relation "product" already exists`

The tables already exist but Flyway has no history of creating them (e.g., they were created manually or by a previous `ddl-auto=create` run).

**Option A** (non-destructive): Tell Flyway the baseline has already been applied:

```bash
# Marks the current schema state as V1, skipping the migration
mvn flyway:baseline -Dflyway.baselineVersion=1
```

**Option B** (destructive — dev only): Drop and recreate the schema:

```sql
DROP SCHEMA public CASCADE;
CREATE SCHEMA public;
```

Then restart — Flyway will apply V1 cleanly.

---

### `403 Forbidden` when calling a write endpoint

1. Confirm your JWT belongs to a user with `ROLE_ADMIN` — decode the token at [jwt.io](https://jwt.io) and check the roles in the payload.
2. Confirm the token has not expired — check the `exp` claim.
3. Confirm the header is correctly formatted: `Authorization: Bearer <token>` (space after "Bearer", no extra characters).

---

### `401 Unauthorized` — "Refresh token has expired"

Refresh tokens expire after 7 days. The user must log in again:

```http
POST /api/v1/auth/login
```

---

### Swagger UI shows no endpoints / blank page

Check you are on the correct URL: `http://localhost:8080/swagger-ui.html`

If running behind a reverse proxy, ensure `server.forward-headers-strategy=framework` is set and the proxy forwards `X-Forwarded-Host` and `X-Forwarded-Proto` headers.

---

### Tests fail with `No qualifying bean of type 'X'`

`@WebMvcTest` loads only the web layer. Any bean injected into a controller but not part of that slice must be declared with `@MockBean` in the test class. If you add a new dependency to a controller, add a matching `@MockBean` annotation to `ProductControllerTest`.

---

### Port 8080 already in use

Change the port in `application.properties`:

```properties
server.port=8081
```

Or kill the process occupying 8080:

```bash
# macOS / Linux
lsof -ti:8080 | xargs kill -9

# Windows
netstat -ano | findstr :8080
taskkill /PID <PID> /F
```

---

*For questions or issues, open a GitHub issue or contact `support@products-api.com`.*