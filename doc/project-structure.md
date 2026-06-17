# Project Structure

Maven monorepo using **DDD** and **Hexagonal Architecture** (ports & adapters).

- **Stack:** Java 21, Spring Boot 3.3, Maven
- **Base package:** `com.flashsale.auth`

## Repository Layout

```text
interview/
├── pom.xml                              # Root parent (Spring Boot BOM, Java 21)
├── doc/
│   ├── Functional and Non-Functional Requirements.md
│   ├── High-Level Design_ FlashSale Service.md
│   └── project-structure.md
├── http/
│   └── auth.http                        # REST Client API requests
└── services/
    └── auth-service/                    # Auth bounded context
        ├── pom.xml
        ├── auth-domain/
        ├── auth-application/
        ├── auth-infrastructure/
        └── auth-bootstrap/
```

## Module Dependency

```text
auth-bootstrap → auth-infrastructure → auth-application → auth-domain
```

| Module | Role | Spring allowed |
|--------|------|----------------|
| `auth-domain` | Aggregates, value objects, domain events, domain ports | No |
| `auth-application` | Use cases, commands, application ports | No |
| `auth-infrastructure` | REST, JPA, JWT, OTP adapters | Yes |
| `auth-bootstrap` | Spring Boot entry, config, Flyway migrations | Yes |

## Auth Service Detail

```text
services/auth-service/
├── pom.xml
│
├── auth-domain/
│   └── src/main/java/com/flashsale/auth/domain/
│       ├── model/
│       │   ├── User.java                # Aggregate root + entity
│       │   ├── UserId.java              # Value object
│       │   ├── Identifier.java          # Value object
│       │   ├── OtpChallenge.java        # Value object
│       │   └── UserBalance.java         # Value object
│       ├── event/
│       │   ├── UserRegisteredEvent.java
│       │   └── UserVerifiedEvent.java
│       ├── exception/
│       │   ├── DuplicateUserException.java
│       │   ├── InvalidOtpException.java
│       │   └── UserNotFoundException.java
│       └── port/
│           └── UserRepository.java
│
├── auth-application/
│   └── src/main/java/com/flashsale/auth/application/
│       ├── port/
│       │   ├── in/                      # Inbound ports (use cases)
│       │   │   ├── RegisterUserUseCase.java
│       │   │   ├── VerifyOtpUseCase.java
│       │   │   ├── LoginUseCase.java
│       │   │   └── LogoutUseCase.java
│       │   └── out/                     # Outbound ports
│       │       ├── UserRepositoryPort.java
│       │       ├── IdentifierExistencePort.java
│       │       ├── OtpSenderPort.java
│       │       ├── PasswordEncoderPort.java
│       │       ├── TokenProviderPort.java
│       │       └── TokenBlacklistPort.java
│       ├── dto/
│       │   ├── RegisterCommand.java
│       │   ├── VerifyOtpCommand.java
│       │   └── LoginCommand.java
│       └── service/
│           └── AuthApplicationService.java
│
├── auth-infrastructure/
│   └── src/main/java/com/flashsale/auth/infrastructure/
│       ├── adapter/
│       │   ├── in/web/                  # Driving adapter (REST)
│       │   │   ├── AuthController.java
│       │   │   ├── request/
│       │   │   │   ├── RegisterRequest.java
│       │   │   │   ├── VerifyOtpRequest.java
│       │   │   │   └── LoginRequest.java
│       │   │   └── response/
│       │   │       ├── MessageResponse.java
│       │   │       └── TokenResponse.java
│       │   └── out/                     # Driven adapters
│       │       ├── persistence/
│       │       │   ├── UserJpaEntity.java
│       │       │   ├── UserJpaRepository.java
│       │       │   ├── UserRepositoryAdapter.java
│       │       │   └── UserMapper.java
│       │       ├── security/
│       │       │   ├── BcryptPasswordEncoderAdapter.java
│       │       │   ├── JwtTokenProviderAdapter.java
│       │       │   └── InMemoryTokenBlacklistAdapter.java
│       │       ├── otp/
│       │       │   └── ConsoleOtpSenderAdapter.java
│       │       └── cache/
│       │           ├── Crc32BitOffsetCalculator.java
│       │           └── RedisIdentifierExistenceAdapter.java
│       └── config/
│           ├── BeanConfig.java
│           ├── JpaConfig.java
│           ├── RedisConfig.java
│           └── SecurityConfig.java
│
└── auth-bootstrap/
    └── src/main/
        ├── java/com/flashsale/auth/
        │   └── AuthApplication.java
        └── resources/
            ├── application.yml
            └── db/migration/
                └── V1__init_auth_schema.sql
```

## DDD Mapping

| Concept | Java location | Example |
|---------|---------------|---------|
| Aggregate root | `domain/model/` | `User.java` |
| Value object | `domain/model/` | `UserId.java`, `Identifier.java` |
| Domain event | `domain/event/` | `UserRegisteredEvent.java` |
| Domain port | `domain/port/` | `UserRepository.java` |
| Use case (inbound port) | `application/port/in/` | `RegisterUserUseCase.java` |
| Application port (outbound) | `application/port/out/` | `IdentifierExistencePort.java` |
| REST adapter (inbound) | `infrastructure/adapter/in/web/` | `AuthController.java` |
| DB adapter (outbound) | `infrastructure/adapter/out/persistence/` | `UserRepositoryAdapter.java` |
| Cache adapter (outbound) | `infrastructure/adapter/out/cache/` | `RedisIdentifierExistenceAdapter.java` |
| Persistence model | `infrastructure/adapter/out/persistence/` | `UserJpaEntity.java` |

> **Note:** `UserJpaEntity` is a database mapping class, not a domain entity. Domain logic stays in `User.java`.

## API Endpoints

| Method | Path | Use case |
|--------|------|----------|
| POST | `/auth/register` | `RegisterUserUseCase` |
| POST | `/auth/verify-otp` | `VerifyOtpUseCase` |
| POST | `/auth/login` | `LoginUseCase` |
| POST | `/auth/logout` | `LogoutUseCase` |

Test requests: `http/auth.http`

## Run

### Local (Maven)

```bash
cd services/auth-service/auth-bootstrap
mvn spring-boot:run
```

Server: `http://localhost:8081` (requires Redis on `localhost:6379`)

### Docker Compose

```bash
cd environments
docker compose up --build -d
docker compose down
```

Server: `http://localhost:8081`

Services:
- `auth-service` — Spring Boot auth API (profile: `docker`)
- `mariadb` — persistent database (`authdb`, user/pass: `auth`/`auth`, port `3306`)
- `redis` — register bitmap (internal network only)

Data persists in Docker volume `mariadb-data`.

## Planned Services

Future bounded contexts follow the same 4-module pattern:

```text
services/
├── auth-service/           # done
├── flashsale-service/      # planned
└── inventory-service/      # planned
```

Each service will have:

```text
{service}-domain/
{service}-application/
{service}-infrastructure/
{service}-bootstrap/
```
