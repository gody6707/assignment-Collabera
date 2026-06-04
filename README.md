# Book Library System

REST API for registering borrowers, registering books, listing books, borrowing a book, and returning a book.

## Requirements

- Java 17
- Maven wrapper included in the repository

## Run Locally

```bash
./mvnw spring-boot:run
```

The API runs on `http://localhost:8080` by default.

## Configuration

The application is configurable through environment variables:

| Variable | Default |
| --- | --- |
| `SERVER_PORT` | `8080` |
| `APP_OPENAPI_TITLE` | `Book Library System API` |
| `APP_OPENAPI_DESCRIPTION` | REST API description |
| `APP_OPENAPI_VERSION` | `v1` |
| `APP_SECURITY_USERNAME` | `admin` |
| `APP_SECURITY_PASSWORD` | `admin` |
| `SPRING_DATASOURCE_URL` | `jdbc:h2:mem:library;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE` |
| `SPRING_DATASOURCE_USERNAME` | `sa` |
| `SPRING_DATASOURCE_PASSWORD` | empty |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `validate` |
| `SPRING_FLYWAY_ENABLED` | `true` |
| `SPRING_FLYWAY_LOCATIONS` | `classpath:db/migration` |
| `SPRING_H2_CONSOLE_ENABLED` | `false` |
| `SPRINGDOC_API_DOCS_ENABLED` | `true` |
| `SPRINGDOC_SWAGGER_UI_ENABLED` | `true` |

H2 is the default database because it keeps the assignment easy to run without external services while still exercising JPA persistence. Flyway owns schema migrations from `src/main/resources/db/migration`; Hibernate validates the schema at startup. PostgreSQL runtime support is included for non-local environments; set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` to point the service at PostgreSQL.

## Security

API endpoints under `/api/**` use HTTP Basic authentication. The default local credentials are:

- Username: `admin`
- Password: `admin`

Override them with `APP_SECURITY_USERNAME` and `APP_SECURITY_PASSWORD` in non-local environments. Swagger UI and OpenAPI JSON are public so the API can be explored without credentials, but secured API calls from Swagger require using the Authorize button.

## API Usage

All API endpoints are rooted at `http://localhost:8080/api` when running locally. API calls require HTTP Basic authentication unless noted otherwise.

```bash
export BASE_URL=http://localhost:8080
export AUTH=admin:admin
```

### Endpoint Summary

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/borrowers` | Register a borrower. |
| `GET` | `/api/borrowers/{borrowerId}` | Get one borrower by id. |
| `POST` | `/api/books` | Register a physical book copy. |
| `GET` | `/api/books` | List all registered book copies. |
| `GET` | `/api/books/{bookId}` | Get one book copy by id. |
| `POST` | `/api/borrowers/{borrowerId}/books/{bookId}/borrow` | Borrow an available book. |
| `POST` | `/api/borrowers/{borrowerId}/books/{bookId}/return` | Return a borrowed book. |

### Data Shapes

Register borrower request:

```json
{
  "name": "Ada Lovelace",
  "email": "ada@example.com"
}
```

Borrower response:

```json
{
  "id": 1,
  "name": "Ada Lovelace",
  "email": "ada@example.com"
}
```

Register book request:

```json
{
  "isbn": "9780134685991",
  "title": "Effective Java",
  "author": "Joshua Bloch"
}
```

Book response:

```json
{
  "id": 1,
  "isbn": "9780134685991",
  "title": "Effective Java",
  "author": "Joshua Bloch",
  "available": true,
  "borrowedByBorrowerId": null
}
```

Validation rules:

- `name`, `email`, `isbn`, `title`, and `author` are required and cannot be blank.
- `email` must be a valid email address.
- `isbn` is limited to 32 characters.
- `name`, `email`, `title`, and `author` are limited to 255 characters.

### Register a Borrower

Creates a borrower and returns `201 Created` with a `Location` header pointing to the new borrower.

```bash
curl -i -X POST "$BASE_URL/api/borrowers" \
  -u "$AUTH" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ada Lovelace","email":"ada@example.com"}'
```

Example response body:

```json
{
  "id": 1,
  "name": "Ada Lovelace",
  "email": "ada@example.com"
}
```

### Get a Borrower

```bash
curl -i "$BASE_URL/api/borrowers/1" \
  -u "$AUTH"
```

### Register a Book

Creates a physical book copy and returns `201 Created` with a `Location` header pointing to the new book.

```bash
curl -i -X POST "$BASE_URL/api/books" \
  -u "$AUTH" \
  -H 'Content-Type: application/json' \
  -d '{"isbn":"9780134685991","title":"Effective Java","author":"Joshua Bloch"}'
```

Multiple copies can be registered by repeating the request with the same `isbn`, `title`, and `author`. Each copy gets a different `id`. A request with the same `isbn` but a different `title` or `author` returns `409 Conflict`.

### List Books

Returns every registered physical book copy.

```bash
curl -i "$BASE_URL/api/books" \
  -u "$AUTH"
```

Example response body:

```json
[
  {
    "id": 1,
    "isbn": "9780134685991",
    "title": "Effective Java",
    "author": "Joshua Bloch",
    "available": true,
    "borrowedByBorrowerId": null
  }
]
```

### Get a Book

```bash
curl -i "$BASE_URL/api/books/1" \
  -u "$AUTH"
```

### Borrow a Book

Borrows an available book for the borrower and returns the updated book state.

```bash
curl -i -X POST "$BASE_URL/api/borrowers/1/books/1/borrow" \
  -u "$AUTH"
```

Example response body:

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

If the borrower or book does not exist, the API returns `404 Not Found`. If the book is already borrowed, it returns `409 Conflict`.

### Return a Book

Returns a borrowed book and marks it available again.

```bash
curl -i -X POST "$BASE_URL/api/borrowers/1/books/1/return" \
  -u "$AUTH"
```

Example response body:

```json
{
  "id": 1,
  "isbn": "9780134685991",
  "title": "Effective Java",
  "author": "Joshua Bloch",
  "available": true,
  "borrowedByBorrowerId": null
}
```

Returning a book that is not borrowed, or returning a book borrowed by another borrower, returns `409 Conflict`.

### Error Responses

Errors use Spring `ProblemDetail` JSON.

Example validation error:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed",
  "instance": "/api/borrowers",
  "timestamp": "2026-06-03T17:00:00+07:00",
  "validationErrors": {
    "email": "must be a well-formed email address"
  }
}
```

Common status codes:

| Status | Meaning |
| --- | --- |
| `201 Created` | Borrower or book was created. |
| `200 OK` | Lookup, list, borrow, or return operation succeeded. |
| `400 Bad Request` | Request JSON failed validation. |
| `401 Unauthorized` | Missing or invalid Basic Auth credentials. |
| `404 Not Found` | Borrower or book id does not exist. |
| `409 Conflict` | Duplicate borrower email, ISBN metadata mismatch, invalid borrow state, or wrong borrower returning a book. |

## Swagger / OpenAPI

Swagger UI is available after starting the app:

- UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Postman

Import `postman/book-library-system.postman_collection.json` into Postman. The collection uses these default variables:

- `baseUrl`: `http://localhost:8080`
- `username`: `admin`
- `password`: `admin`

Run `Register Borrower` and `Register Book` first; their response scripts save `borrowerId` and `bookId` for the borrow, return, and lookup requests.

## 12-Factor App Alignment

This project demonstrates partial conformance to the [Twelve-Factor App](https://12factor.net/) methodology for a small take-home service.

| Factor | Current alignment |
| --- | --- |
| Codebase | Single application codebase with one Maven project. |
| Dependencies | Dependencies are explicitly declared in `pom.xml`; Maven wrapper keeps build tooling reproducible. |
| Config | Runtime configuration is externalized through environment variables in `application.properties`. |
| Backing Services | Database is attached through `SPRING_DATASOURCE_*`; H2 is local default and PostgreSQL runtime support is included. |
| Build, Release, Run | Build and run are separate commands: `./mvnw test`, `./mvnw package`, `./mvnw spring-boot:run`, and Docker image execution. |
| Processes | The service is stateless at the application layer; persisted state lives in the database. |
| Port Binding | The app exposes HTTP directly through Spring Boot on configurable `SERVER_PORT`. |
| Concurrency | Can run as multiple independent service instances when pointed at a shared database. |
| Disposability | Spring Boot supports fast startup/shutdown; no background worker state is held in memory. |
| Dev/Prod Parity | Same app can run locally with H2 or in deployed environments with PostgreSQL via env config. |
| Logs | Logs are written to stdout/stderr through Spring Boot defaults. |
| Admin Processes | Database migrations run as startup-admin work through Flyway migration files. |

Known limits: production-grade secret management, deployment release promotion, and operational scaling are environment concerns outside this repository. Do not use default credentials in production.

## Assumptions

- Borrower email addresses are unique.
- ISBN values are stored as trimmed strings and are not check-digit validated.
- Title and author equality for the same ISBN is exact after trimming.
- Borrowing is per physical book id, not per ISBN.
- A borrower can borrow multiple different books at the same time.
- A book can only be returned by the borrower who currently has it.

## Tests

```bash
./mvnw test
```

The spy-based API integration test writes JSON result artifacts to `target/test-results/library-api-spy-integration-test.json` and `target/surefire-reports/TEST-com.assignment.book.assignment.api.LibraryApiSpyIntegrationTests.json`.

## Coverage

Generate the JaCoCo coverage report with:

```bash
./mvnw verify
```

Report outputs:

- HTML: `target/site/jacoco/index.html`
- XML: `target/site/jacoco/jacoco.xml`
- CSV: `target/site/jacoco/jacoco.csv`

The Maven build enforces minimum coverage of `90%` line coverage and `50%` branch coverage.

## CI/CD

GitHub Actions workflows are included under `.github/workflows`:

- `ci.yml` runs on pull requests and pushes to `main` or `master`. It sets up Java 17, runs `./mvnw -B verify`, uploads the JaCoCo report artifact, and builds the Docker image without publishing it.
- `docker-publish.yml` runs on pushes to `main` or `master`, version tags matching `v*.*.*`, or manual dispatch. It builds and publishes the Docker image to GitHub Container Registry as `ghcr.io/<owner>/<repo>`.

Publishing uses the built-in `GITHUB_TOKEN`; ensure GitHub Actions has package write permissions enabled for the repository.

## Container

```bash
docker build -t book-library-system .
docker run --rm -p 8080:8080 book-library-system
```
