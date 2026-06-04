# Book Library System

## Problem Statement

Build a RESTful API that manages a simple library system. The API allows a user to register borrowers, register books, list books, borrow a book, and return a borrowed book.

The implementation in this repository uses Java 17, Spring Boot, Spring MVC, Spring Data JPA, Spring Security, Flyway, H2 for local execution, PostgreSQL runtime support, Docker, GitHub Actions, and JaCoCo coverage reporting.

## Task Scope

The API supports the following actions:

1. Register a new borrower to the library.
2. Register a new book to the library.
3. List all books in the library.
4. Get a borrower by id.
5. Get a book by id.
6. Borrow a book on behalf of a borrower.
7. Return a borrowed book.

## Data Models

### Borrower

A borrower represents a library member.

| Field | Type | Rule |
| --- | --- | --- |
| `id` | `Long` | Database-generated primary key. |
| `name` | `String` | Required, maximum 255 characters. |
| `email` | `String` | Required, valid email, maximum 255 characters, unique. |

### Book

A book represents a physical book copy in the library.

| Field | Type | Rule |
| --- | --- | --- |
| `id` | `Long` | Database-generated primary key. |
| `isbn` | `String` | Required, maximum 32 characters. |
| `title` | `String` | Required, maximum 255 characters. |
| `author` | `String` | Required, maximum 255 characters. |
| `borrowedByBorrowerId` | `Long` | Null when the book is available; borrower id when borrowed. |
| `version` | `Long` | JPA optimistic-lock version column. |

ISBN behavior:

- Two books with the same title, author, and ISBN are treated as separate physical copies.
- Two books with the same ISBN but different title or author are rejected.
- Multiple physical copies with the same ISBN, title, and author are allowed.

## Architecture

The application follows a standard layered Spring Boot structure.

| Layer | Package | Responsibility |
| --- | --- | --- |
| API | `com.assignment.book.assignment.api` | REST controllers and HTTP routing. |
| DTO | `com.assignment.book.assignment.api.dto` | Request validation and response payloads. |
| Service | `com.assignment.book.assignment.service` | Business rules, transactions, and conflict handling. |
| Domain | `com.assignment.book.assignment.domain` | JPA entities and domain behavior. |
| Repository | `com.assignment.book.assignment.repository` | Database access with Spring Data JPA. |
| Support | `com.assignment.book.assignment.support` | ProblemDetail error handling and custom exceptions. |
| Config | `com.assignment.book.assignment.config` | Security and OpenAPI configuration. |

## API Endpoints

Base URL for local execution: `http://localhost:8080`.

All `/api/**` endpoints require HTTP Basic authentication.

Default local credentials:

- Username: `admin`
- Password: `admin`

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/borrowers` | Register a borrower. |
| `GET` | `/api/borrowers/{borrowerId}` | Get borrower details. |
| `POST` | `/api/books` | Register a physical book copy. |
| `GET` | `/api/books` | List all books. |
| `GET` | `/api/books/{bookId}` | Get book details. |
| `POST` | `/api/borrowers/{borrowerId}/books/{bookId}/borrow` | Borrow an available book. |
| `POST` | `/api/borrowers/{borrowerId}/books/{bookId}/return` | Return a borrowed book. |

## Example API Usage

### Register Borrower

```bash
curl -i -X POST http://localhost:8080/api/borrowers \
  -u admin:admin \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ada Lovelace","email":"ada@example.com"}'
```

Example response:

```json
{
  "id": 1,
  "name": "Ada Lovelace",
  "email": "ada@example.com"
}
```

### Register Book

```bash
curl -i -X POST http://localhost:8080/api/books \
  -u admin:admin \
  -H 'Content-Type: application/json' \
  -d '{"isbn":"9780134685991","title":"Effective Java","author":"Joshua Bloch"}'
```

Example response:

```json
{
  "id": 1,
  "isbn": "9780134685991",
  "title": "Effective Java",
  "author": "Joshua Bloch",
  "available": true
}
```

### Borrow Book

```bash
curl -i -X POST http://localhost:8080/api/borrowers/1/books/1/borrow \
  -u admin:admin
```

Example response:

```json
{
  "id": 1,
  "isbn": "9780134685991",
  "title": "Effective Java",
  "author": "Joshua Bloch",
  "available": false,
  "borrowedByBorrowerId": 1
}
```

### Return Book

```bash
curl -i -X POST http://localhost:8080/api/borrowers/1/books/1/return \
  -u admin:admin
```

Example response:

```json
{
  "id": 1,
  "isbn": "9780134685991",
  "title": "Effective Java",
  "author": "Joshua Bloch",
  "available": true
}
```

## Validation and Error Handling

Validation rules are applied with Jakarta Bean Validation annotations on request DTOs.

| Request | Validation |
| --- | --- |
| Register borrower | `name` is required, `email` is required and must be valid. |
| Register book | `isbn`, `title`, and `author` are required. |
| Length limits | `isbn` max 32 characters; text fields max 255 characters. |

Errors are returned using Spring `ProblemDetail` JSON.

Common responses:

| Status | Cause |
| --- | --- |
| `400 Bad Request` | Request body fails validation. |
| `401 Unauthorized` | Missing or invalid HTTP Basic credentials. |
| `404 Not Found` | Borrower or book id does not exist. |
| `409 Conflict` | Duplicate borrower email, ISBN metadata mismatch, book already borrowed, book not borrowed, or wrong borrower returning a book. |

Example validation error:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed",
  "instance": "/api/borrowers",
  "validationErrors": {
    "email": "must be a well-formed email address"
  }
}
```

## Database Design

Schema migration is managed by Flyway in `src/main/resources/db/migration/V1__create_library_schema.sql`.

Tables:

1. `borrowers`
   - Primary key: `id`
   - Unique constraint: `email`
2. `books`
   - Primary key: `id`
   - Foreign key: `borrowed_by_borrower_id` references `borrowers(id)`
   - Index: `idx_books_isbn`

H2 is used by default for local execution. PostgreSQL runtime support is included for non-local environments by setting `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.

## Concurrency Control

Borrowing and returning use transactional service methods. Book lookup for borrow and return uses pessimistic write locking through `BookRepository.findByIdForUpdate(...)`.

This prevents two borrowers from successfully borrowing the same physical book copy at the same time.

## Security

The application uses HTTP Basic authentication for `/api/**` routes.

Credentials are externalized:

```properties
app.security.username=${APP_SECURITY_USERNAME:admin}
app.security.password=${APP_SECURITY_PASSWORD:admin}
```

Best practice:

- Keep `admin/admin` only for local development.
- Override credentials in deployed environments.
- Store production secrets in environment or platform secret management.

Swagger UI and OpenAPI JSON are public for API exploration.

## OpenAPI and Postman

Swagger UI:

- `http://localhost:8080/swagger-ui/index.html`

OpenAPI JSON:

- `http://localhost:8080/v3/api-docs`

Postman collection:

- `postman/book-library-system.postman_collection.json`

The Postman collection includes default variables for `baseUrl`, `username`, and `password`.

## Testing

Test coverage includes:

1. Spring context loading.
2. Full borrower and book registration flow.
3. Borrow and return flow.
4. Duplicate ISBN metadata conflict.
5. Duplicate borrow prevention.
6. Request validation errors.
7. Unauthenticated API rejection.
8. OpenAPI documentation exposure.
9. Full spy-based integration test that verifies controller-to-service delegation.

Run tests:

```bash
./mvnw test
```

Run full verification with coverage:

```bash
./mvnw verify
```

## Test Reports

Surefire reports are generated in:

- `target/surefire-reports`

The spy-based integration test also exports JSON result artifacts:

- `target/test-results/library-api-spy-integration-test.json`
- `target/surefire-reports/TEST-com.assignment.book.assignment.api.LibraryApiSpyIntegrationTests.json`

JaCoCo coverage reports are generated in:

- HTML: `target/site/jacoco/index.html`
- XML: `target/site/jacoco/jacoco.xml`
- CSV: `target/site/jacoco/jacoco.csv`

Current verified coverage:

| Metric | Coverage |
| --- | --- |
| Line | `93.48%` |
| Branch | `59.09%` |
| Instruction | `89.67%` |
| Method | `88.68%` |

The Maven build enforces minimum coverage of `90%` line coverage and `50%` branch coverage.

## CI/CD

GitHub Actions workflows are included under `.github/workflows`.

### CI

`ci.yml` runs on pull requests and pushes to `main` or `master`.

Pipeline steps:

1. Check out source code.
2. Set up Java 17.
3. Run `./mvnw -B verify`.
4. Upload JaCoCo report artifact.
5. Build Docker image without publishing.

### Docker Publish

`docker-publish.yml` runs on pushes to `main`, `master`, version tags matching `v*.*.*`, or manual dispatch.

Pipeline steps:

1. Verify the Maven build.
2. Build the Docker image.
3. Publish image to GitHub Container Registry using `GITHUB_TOKEN`.

## Containerization

Build image:

```bash
docker build -t book-library-system .
```

Run container:

```bash
docker run --rm -p 8080:8080 \
  -e APP_SECURITY_USERNAME=admin \
  -e APP_SECURITY_PASSWORD=admin \
  book-library-system
```

The Dockerfile uses a multi-stage build:

1. Build stage: Eclipse Temurin 17 JDK.
2. Runtime stage: Eclipse Temurin 17 JRE.

## Configuration

Important environment variables:

| Variable | Purpose | Default |
| --- | --- | --- |
| `SERVER_PORT` | HTTP port | `8080` |
| `APP_SECURITY_USERNAME` | Basic Auth username | `admin` |
| `APP_SECURITY_PASSWORD` | Basic Auth password | `admin` |
| `SPRING_DATASOURCE_URL` | JDBC URL | H2 in-memory database |
| `SPRING_DATASOURCE_USERNAME` | Database username | `sa` |
| `SPRING_DATASOURCE_PASSWORD` | Database password | empty |
| `SPRING_FLYWAY_ENABLED` | Enable Flyway migrations | `true` |
| `SPRINGDOC_SWAGGER_UI_ENABLED` | Enable Swagger UI | `true` |

## Assumptions

1. Borrower email addresses are unique.
2. ISBN values are stored as trimmed strings and are not check-digit validated.
3. Title and author equality for the same ISBN is exact after trimming.
4. Borrowing is performed by physical book id, not by ISBN.
5. A borrower can borrow multiple different books at the same time.
6. A book can only be returned by the borrower who currently has it.
7. H2 is acceptable for local development and automated tests.
8. PostgreSQL can be used in deployed environments through environment configuration.

## Requirement Mapping

| Requirement | Implementation |
| --- | --- |
| Use Java 17 and Spring Boot | Configured in `pom.xml`; application uses Spring Boot 4.0.6. |
| Configurable runtime environment | Environment variables in `application.properties`. |
| Package dependencies | Maven dependencies and Maven wrapper. |
| Data validation | Jakarta Bean Validation DTO annotations. |
| Error handling | `ApiExceptionHandler` with ProblemDetail JSON. |
| Store borrower and book data | JPA entities, repositories, Flyway schema. |
| REST API endpoints | `BookController` and `BorrowerController`. |
| Multiple copies per ISBN | Service allows same ISBN with same title and author. |
| Prevent mismatched ISBN metadata | Service returns `409 Conflict`. |
| Prevent double borrowing | Pessimistic lock and availability check. |
| Clear API documentation | README, Swagger UI, Postman collection, this document. |
| Assumption documentation | Assumptions section in README and this document. |
