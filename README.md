# Personal Finance

A personal expense-tracking web app: record spending, organize it by category, log monthly income, and see a dashboard of income vs. spending with a category breakdown.

This is the foundation for a longer-term goal — see [Vision](#vision) below — but this repository currently implements only the first milestone described in [Current scope](#current-scope).

## Vision

This project aims to become an open-source, privacy-focused personal financial intelligence platform.

Future capabilities may include:

- AI-powered financial analysis
- MCP integration
- AI evaluations
- forecasting
- receipt processing
- bank synchronization
- mobile applications
- local/private AI
- hosted SaaS

None of the above is implemented yet. Treat every mention of these as future direction, not current functionality.

## Current scope

**Milestone 1**: a user can register, log in, create categories, add spending entries, and see their monthly spending on a dashboard.

Concretely:

- Register, log in, log out (Spring Security, BCrypt-hashed passwords)
- Create and delete categories, scoped to the logged-in user
- Create, edit, and delete spending entries (date, amount, description, category)
- Record one income figure per calendar month
- A dashboard for a selected month showing income, total spent, remaining, and a category breakdown with a pie chart
- All financial data is isolated per user and enforced on the backend, not just hidden in the UI

Not implemented (deliberately out of scope for this milestone): AI features of any kind, bank integrations, receipt processing, forecasting, multiple income sources, mobile clients, a hosted/SaaS mode.

## Technology stack

- Java 21, Spring Boot 4.1 (Spring Framework 7)
- Spring MVC + Thymeleaf (server-rendered HTML, no JS framework)
- Spring Data JPA + Hibernate
- Spring Security (form login)
- SQLite (see [Database](#database) for why, instead of the more common PostgreSQL)
- Flyway for schema migrations
- JUnit 5, Mockito, AssertJ, Spring Boot Test

## Database

The project brief this was built from specifies PostgreSQL, but this repository was explicitly built against **SQLite** instead, for a simpler local-first setup (no separate database server to install or run). That choice has real consequences, documented as they were discovered:

- SQLite disables foreign-key enforcement per connection by default; it's turned on explicitly via `PRAGMA foreign_keys = ON` (see `application.properties`).
- SQLite has no true arbitrary-precision decimal type. Money columns are `NUMERIC(12,2)`, but SQLite's storage doesn't preserve input scale on its own — a custom `MoneyConverter` re-normalizes every `BigDecimal` to two decimal places on read. All money **totals** (monthly spending, category breakdowns, remaining balance) are computed in Java with `BigDecimal`, never with SQL `SUM()`, since SQLite evaluates SQL-side aggregates as IEEE754 doubles internally regardless of column type.
- A custom Hibernate dialect (`PersonalFinanceSQLiteDialect`) fixes a gap in Hibernate's bundled SQLite dialect, which doesn't translate SQLite constraint-violation errors into Spring's `DataIntegrityViolationException` on its own.

If you want to see the underlying reasoning, the git history documents each of these as they were found and fixed (search commit messages for "SQLite").

The database file defaults to `./personal-finance.db` in the working directory the app is run from, and is created automatically on first run. Override the path with the `PERSONAL_FINANCE_DB_PATH` environment variable — see `.env.example`. If you point it at a subdirectory, that directory must already exist (SQLite creates the file but not missing parent directories).

## Local setup

Requirements:

- Java 21 (a JDK, not just a JRE)
- No separate database server needed — SQLite is file-based

```bash
git clone <this-repo>
cd personal-finance-java-spring
./mvnw test        # run the test suite
./mvnw spring-boot:run   # start the dev server on http://localhost:8080
```

Then open http://localhost:8080/register in a browser.

Optionally copy `.env.example` to `.env` (or otherwise set `PERSONAL_FINANCE_DB_PATH`) if you want the database file somewhere other than the project root.

## Running tests

```bash
./mvnw test      # unit + repository + controller/integration tests
./mvnw verify     # everything above, plus packaging the jar
```

Tests run against an in-memory SQLite database (`file::memory:?cache=shared`), never against the file used by the running dev server.

## Project structure

```text
src/
├── main/
│   ├── java/dev/decio/personalfinance/
│   │   ├── config/       # Spring Security config, custom UserDetailsService, custom Hibernate dialect
│   │   ├── controller/   # Thymeleaf-backed MVC controllers, one per feature
│   │   ├── model/        # JPA entities and converters
│   │   ├── repository/   # Spring Data JPA repositories
│   │   └── service/      # Business logic: ownership checks, calculations, orchestration
│   └── resources/
│       ├── db/migration/ # Flyway migrations (schema is owned here, not by Hibernate)
│       └── templates/    # Thymeleaf views
└── test/
    └── java/dev/decio/personalfinance/   # mirrors the main package structure
```

Each service method that touches another user's data checks ownership explicitly and reports it as "not found" rather than "forbidden," so a request can't be used to probe whether a given id belongs to someone else.

## Current limitations

- One income figure per user per month; no multiple income sources
- No category editing (create/delete only) or category hierarchy
- No pagination on spending-entry or category lists
- No password reset / email verification flow
- The pie chart is a small hand-rolled `conic-gradient`, not a full charting library
- No Testcontainers/PostgreSQL-specific testing, since the project runs on SQLite

## Future roadmap

Beyond milestone 1, in no particular committed order: category editing, spending-entry pagination and filtering, multiple income sources, and then — once the foundation is solid — the longer-term vision items listed above (AI-assisted analysis, forecasting, bank sync, mobile, etc.), each introduced only when there's a concrete requirement for it.
