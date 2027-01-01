# SeatBook Backend

A Spring Boot REST API for movie seat booking that safely handles concurrent bookings, preventing double booking with pessimistic locking. It uses idempotency keys for safe retries and supports temporary seat holds. Built with Java 17, Spring Security (JWT), PostgreSQL and Flyway.

## Highlights

- Prevents double booking with pessimistic row locks, consistent lock ordering and a unique database constraint
- Idempotent booking API using an `Idempotency-Key` header and a request hash
- Temporary seat holds (5 minutes, one renewal, at most 5 active holds per user)
- Scheduled job that releases expired holds every minute
- JWT authentication, BCrypt password hashing and admin-only management APIs
- PostgreSQL schema versioned with Flyway
- 35 unit, integration and concurrency tests
- Concurrency test: 1,000 simultaneous requests for one seat give exactly 1 booking and 999 `409 Conflict` responses

## How a Booking Works

1. The API checks whether the `Idempotency-Key` was already used. The same user with the same request gets the original booking back; anything else gets `409`.
2. Inside a transaction, the selected seats are locked in ascending ID order (`SELECT ... FOR UPDATE`), which avoids deadlocks between overlapping requests.
3. The key is checked again after the locks are acquired.
4. Each seat is validated: it must be available, held by this user, or have an expired hold.
5. The booking, its seats and the idempotency record are saved together, or not at all.

## Tech Stack

| Layer | Technologies |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 4.2.0, Spring Data JPA (Hibernate), Bean Validation |
| Security | Spring Security, OAuth2 Resource Server (JWT, HS256) |
| Database | PostgreSQL, Flyway |
| Testing | JUnit 5, Spring Boot Test, MockMvc |
| Build | Maven |

## Prerequisites

- Java 17+
- PostgreSQL
- Maven wrapper (included)

## Configuration

Create an empty database. Flyway creates the tables on first startup.

```sql
CREATE DATABASE seatbooking_db;
```

Set these environment variables:

```
DB_URL=jdbc:postgresql://localhost:5432/seatbooking_db
DB_USERNAME=<your-db-username>
DB_PASSWORD=<your-db-password>
JWT_SECRET=<base64-encoded 32-byte key>
```

You can generate `JWT_SECRET` by running the `SecretKeyGenerator` class from your IDE.

## Run Locally

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The API runs on `http://localhost:8080`.

### Creating an admin

New registrations get the `USER` role. To use the admin APIs, promote a user and log in again:

```sql
UPDATE app_user SET role = 'ADMIN' WHERE email = 'you@example.com';
```

## Run Tests

Tests need the same environment variables and a running PostgreSQL. They write test data, so use a separate database.

```bash
./mvnw test
```

## API Endpoints

All endpoints except `/api/auth/**` need `Authorization: Bearer <token>`.

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | Public |
| GET | `/api/movies`, `/api/movies/{id}` | User |
| POST | `/api/movies` | Admin |
| PUT, PATCH, DELETE | `/api/movies/{id}` | Admin |
| GET | `/api/shows`, `/api/shows/movie/{movieId}` | User |
| POST | `/api/shows` | Admin |
| GET | `/api/seats` | User |
| POST | `/api/seats` | Admin |
| GET | `/api/show-seats`, `/api/show-seats/show/{showId}` | User |
| POST | `/api/show-seats` | Admin |
| POST | `/api/seat-holds/{showSeatId}` | User |
| POST | `/api/bookings` | User |

### Example: book a seat

```http
POST /api/bookings
Authorization: Bearer <token>
Idempotency-Key: 7f9c2b1e-unique-per-booking
Content-Type: application/json

{ "showId": 1, "showSeatIds": [1, 2] }
```
