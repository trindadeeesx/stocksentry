# StockSentry

[![CI](https://github.com/trindadeeesx/stocksentry/actions/workflows/ci.yml/badge.svg)](https://github.com/trindadeeesx/stocksentry/actions/workflows/ci.yml)
[![API docs](https://img.shields.io/badge/API%20docs-OpenAPI-85ea2d)](https://trindadeeesx.github.io/stocksentry/)

Multi-tenant inventory API for small businesses. It records every stock movement, detects
when a product drops below its minimum, and alerts the team by e-mail, Web Push and a live
Server-Sent Events stream.

**[API reference](https://trindadeeesx.github.io/stocksentry/)** · generated from the running
application in CI and published to GitHub Pages.

## Problems it solves

| Problem | How it is handled |
|---|---|
| Two cashiers sell the last unit at the same time | Movements lock the product row (`SELECT … FOR UPDATE`) and `Product` carries `@Version`. An integration test fires concurrent exits and entries against a real PostgreSQL and proves no overselling and no lost updates. |
| An alert fires for a sale that was rolled back | Alerts are published with `@TransactionalEventListener(AFTER_COMMIT)` and run `@Async`, so they only leave after the movement is committed. |
| A product flapping around its minimum spams the team | An atomic cooldown (`claimAlertSlot`) lets one alert through per window; going back above the minimum resets it. |
| One company sees another company's data | Every query is scoped by tenant, including cache keys and destructive operations. |
| Abuse of public or expensive endpoints | Rate limits on sign-up (per IP), report e-mails (per company) and SSE tickets/streams. |
| Long-lived tokens in SSE URLs | The stream takes a single-use ticket that expires in 30 s instead of the JWT. |

## Architecture

```mermaid
flowchart LR
    client[Web / mobile client] -->|JWT| api[Spring Boot API]
    client -. SSE ticket .-> api
    api --> pg[(PostgreSQL<br/>Flyway migrations)]
    api --> redis[(Redis<br/>cache)]
    api -->|after commit, async| alerts[Alert service]
    alerts --> mail[Resend e-mail]
    alerts --> push[Web Push / VAPID]
    alerts --> sse[SSE hub]
```

The code follows a layered layout: `domain` (entities and events), `application`
(use cases and rules), `infraestructure` (persistence, cache, mail, security) and `web`
(controllers, DTOs and the error contract).

## Stack

Java 21 · Spring Boot 4 · Spring Security with JWT · Spring Data JPA · PostgreSQL 16 ·
Flyway · Redis 7 · springdoc-openapi · JUnit 5 · Testcontainers · Docker Compose ·
GitHub Actions

## Run it

Only Docker is needed:

```bash
docker compose up --build
```

The API starts on `http://localhost:8080` with PostgreSQL and Redis. Create a company and
its admin user, then log in:

```bash
curl -X POST localhost:8080/api/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"tenantName":"Demo Store","tenantSlug":"demo-store","name":"Admin","email":"admin@demo.com","password":"change-me-123"}'
```

E-mail and push providers are disabled by default. To enable them, put `RESEND_API_KEY`,
`RESEND_FROM`, `VAPID_PUBLIC_KEY`, `VAPID_PRIVATE_KEY` and `JWT_SECRET` in a `.env` file.

For development from an IDE, start only the infrastructure with
`docker compose up postgres redis` and create `src/main/resources/application-local.yml`
with the datasource and the secrets above.

## Tests

```bash
./mvnw verify
```

- **Unit tests** cover services, the alert cooldown, rate limiting, SSE tickets and the error
  contract.
- **Integration tests** boot the whole application against PostgreSQL and Redis containers
  (Testcontainers): context startup, the concurrency guarantees above and the OpenAPI export.
  Without Docker on the machine they are skipped; CI always runs them.

CI also builds the Docker image, starts the full Compose stack and checks `/actuator/health`.

## Main endpoints

| Area | Endpoints |
|---|---|
| Auth | `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `GET /api/v1/auth/me` |
| Users (admin) | `POST /api/v1/users`, `GET /api/v1/users` |
| Products | CRUD on `/api/v1/products`, `PATCH /{id}/min-stock`, `GET /critical`, `GET /out-of-stock` |
| Stock | `POST /api/v1/products/{id}/movements`, `GET /api/v1/products/{id}/movements`, `GET /api/v1/movements` |
| Alerts | `/api/v1/alerts/config`, `GET /api/v1/alerts/history`, `POST /api/v1/alerts/report?days=7\|30` |
| Real time | `POST /api/v1/events/ticket`, `GET /api/v1/events?ticket=…`, `/api/v1/push/*` |

Errors always come back as `{"error": "…"}` with a consistent status mapping (404, 409, 422,
429, 502…). The full contract is in the [API reference](https://trindadeeesx.github.io/stocksentry/).
