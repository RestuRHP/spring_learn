# Spring Learn

Spring Boot project with Kotlin — REST API with JWT authentication, PostgreSQL, Redis, encrypted login payload, and profile management.

## Tech Stack

| Component | Technology |
|---|---|
| Framework | Spring Boot 4.2.1 |
| Language | Kotlin 2.4.21 |
| Java | 17 |
| Database | PostgreSQL 16 |
| Cache / Rate Limiter | Redis 7 |
| Auth | JWT (Bearer Token) + RSA/AES encrypted login |
| Rate Limiting | Redis-based login rate limiter |
| Build | Gradle (Kotlin DSL) |
| Container | Docker + Docker Compose |

## Prerequisites

Make sure you have installed:

- **Java 17** or higher
- **Gradle** (or use the wrapper `./gradlew`)
- **Docker & Docker Compose** (to run via container)
- **PostgreSQL** and **Redis** (if running without Docker)

## How to Run

### Option 1: Docker Compose (Recommended)

Run all services (PostgreSQL, Redis, Redis Commander, and the application) at once:

```bash
# Build and run all services
docker compose up --build

# Run in background
docker compose up -d --build

# View logs
docker compose logs -f app

# Stop all services
docker compose down

# Stop and remove volumes (reset database)
docker compose down -v
```

Once running, the application is available at:

| Service | URL |
|---|---|
| API | http://localhost:8080 |
| Redis Commander (GUI) | http://localhost:8081 |

### Option 2: Local Development (Without Docker)

#### 1. Run PostgreSQL and Redis

**PostgreSQL:**

```bash
# Via Docker (PostgreSQL only)
docker run -d \
  --name spring_learn_postgres \
  -e POSTGRES_DB=spring_learn \
  -e POSTGRES_USER=spring \
  -e POSTGRES_PASSWORD=spring \
  -p 5432:5432 \
  postgres:16-alpine
```

**Redis:**

```bash
# Via Docker (Redis only)
docker run -d \
  --name spring_learn_redis \
  -p 6379:6379 \
  redis:7-alpine
```

Or install PostgreSQL and Redis natively on your system.

#### 2. Run the Application

```bash
# From project root
./gradlew bootRun
```

The application will run at `http://localhost:8080`.

### Option 3: Build JAR and Run Manually

```bash
# Build JAR
./gradlew bootJar

# Run JAR
java -jar build/libs/spring_learn-0.0.1-SNAPSHOT.jar
```

## Environment Variables

All configuration can be overridden via environment variables:

| Variable | Default | Description |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/spring_learn` | PostgreSQL connection URL |
| `SPRING_DATASOURCE_USERNAME` | `spring` | Database username |
| `SPRING_DATASOURCE_PASSWORD` | `spring` | Database password |
| `SPRING_DATA_REDIS_HOST` | `localhost` | Redis host |
| `SPRING_DATA_REDIS_PORT` | `6379` | Redis port |
| `JWT_SECRET` | `dev-only-secret-key-must-be-at-least-32-bytes-long!!` | JWT secret key (min 32 bytes) |
| `JWT_ACCESS_EXPIRATION_MS` | `900000` | Access token expiration (15 minutes) |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` | Refresh token expiration (7 days) |
| `SECURE_PAYLOAD_PRIVATE_KEY` | *(empty)* | RSA private key (PEM/DER) for encrypted login payload |

### Example Override via `.env` or Environment

```bash
export JWT_SECRET="my-super-secret-key-that-is-at-least-32-bytes-long"
export SPRING_DATASOURCE_PASSWORD="mydbpassword"
./gradlew bootRun
```

## Testing

```bash
# Run all tests
./gradlew test

# Run tests with coverage
./gradlew test jacocoTestReport
```

## Project Structure

```
spring_learn/
├── src/
│   ├── main/
│   │   ├── kotlin/id/pradana/spring_learn/
│   │   │   ├── application/          # Service layer & DTOs
│   │   │   ├── domain/               # Domain model & repository interface
│   │   │   ├── infrastructure/       # JPA, Redis, Security, JWT, RSA/AES decryptor
│   │   │   └── presentation/         # Controllers & exception handling
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── kotlin/                   # Unit & integration tests
├── build.gradle.kts                  # Gradle build config
├── settings.gradle.kts
├── Dockerfile                        # Multi-stage Docker build
├── docker-compose.yml                # Docker Compose services
├── ENDPOINTS.md                      # API endpoints documentation
├── docs/
│   └── secure-payload-decryptor.md   # Encrypted login payload guide
├── private.pem                       # RSA private key (gitignored)
├── public.pem                        # RSA public key (gitignored)
└── README.md                         # This file
```

## Features

- **JWT Authentication** — Access token (15 min) + Refresh token (7 days) with rotation
- **Encrypted Login** — RSA-OAEP + AES-256-GCM encrypted login payload for mobile clients
- **Login Rate Limiting** — Redis-based, max 5 failed attempts per hour per email+IP
- **Profile Management** — Get, update, and delete user profile
- **Account Deletion** — Soft-delete with archive to `deleted_users` table
- **Password Security** — BCrypt hashing, refresh tokens stored as SHA-256 hashes

## API Documentation

See [`ENDPOINTS.md`](ENDPOINTS.md) for complete API endpoint documentation, including:

- Register, Login, Encrypted Login, Refresh Token
- Public Key retrieval for encrypted login
- Profile management (get, update, delete account)
- JWT Authentication (Bearer Token)
- Request/response examples
- Error handling

See [`docs/secure-payload-decryptor.md`](docs/secure-payload-decryptor.md) for detailed documentation on the encrypted login payload feature, including key generation and configuration.

## Troubleshooting

### Port already in use

If port `5432`, `6379`, or `8080` is already used by another service:

```bash
# Change ports in docker-compose.yml
# PostgreSQL: "5433:5432"
# Redis: "6380:6379"
# App: "8081:8080"
```

Then adjust `application.properties` or environment variables accordingly.

### Database not connecting

Make sure PostgreSQL is running and credentials match:

```bash
# Check PostgreSQL connection
docker exec -it spring_learn_postgres psql -U spring -d spring_learn
```

### Redis not connecting

```bash
# Check Redis connection
docker exec -it spring_learn_redis redis-cli ping
# Should return: PONG
```

### Build failure

```bash
# Clean build
./gradlew clean build

# Or clear Gradle cache
rm -rf ~/.gradle/caches
./gradlew bootRun
```

## License

Private project — not for public distribution.
