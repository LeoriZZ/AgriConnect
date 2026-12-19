# AgriConnect 2.0

**A farm-to-household marketplace for Karnataka.** AgriConnect brings seasonal discovery, direct ordering and grower operations into one web application. Buyers can compare equivalent produce, check out across farms and follow fulfilment. Growers and administrators manage listings, inventory, orders and marketplace approvals.

![AgriConnect homepage with produce from Karnataka](docs/portfolio/home-desktop.webp)

[![v2 checks](https://github.com/LeoriZZ/AgriConnect/actions/workflows/v2-ci.yml/badge.svg?branch=v2)](https://github.com/LeoriZZ/AgriConnect/actions/workflows/v2-ci.yml?query=branch%3Av2)
![Java 21](https://img.shields.io/badge/Java-21-25382D)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4-25382D)
[![MIT License](https://img.shields.io/badge/License-MIT-25382D)](LICENSE)

[Quick start](#quick-start) · [Screenshots](docs/GALLERY.md) · [Architecture](#architecture) · [Verification](#verification) · [Documentation](docs/README.md)

## The problem and the approach

Shoppers need enough context to compare listings and judge whether a crop is actually available. Growers need a way to update stock and receive orders without losing track of their own portion of a multi-farm sale. AgriConnect combines storefronts, seasonal guidance and harvest dates with a Java checkout service that treats current stock, historical prices and grower access as database concerns.

The project has three goals. Make local produce easier to discover and compare, give growers and marketplace administrators clear tools for their work, and demonstrate how Java, React and PostgreSQL support the same transaction from browser to database.

| Role | What they can do |
| --- | --- |
| Customer | Browse the calendar, compare prices by variety and unit, follow farms, save produce, request bulk quotes, apply discounts and review delivered purchases. |
| Farmer | Publish a storefront after approval, manage listings and photos, record harvest and stock data, quote for bulk requests, fulfil orders and review delivery-based sales. |
| Administrator | Review farms, moderate listings and reviews, manage users, edit seasonal reference data, manage marketplace promotions and read operational metrics. |

| Marketplace | Mobile product detail |
| --- | --- |
| ![Marketplace with product and grower filters](docs/portfolio/shop-desktop.webp) | ![Product details on mobile](docs/portfolio/detail-mobile.webp) |

[View the desktop and mobile gallery](docs/GALLERY.md)

## Architecture

| Layer | Technology and responsibility |
| --- | --- |
| Browser | React, TypeScript and Vite for storefronts, checkout and role dashboards |
| API | Java 21, Spring Boot 4, Spring Security, Spring Data JPA and JDBC |
| Database | PostgreSQL 17 and eight Flyway migrations for marketplace data, accounts and operations |
| Quality | JUnit, real PostgreSQL integration tests, Node tests, Playwright, axe and GitHub Actions |
| Operations | Caddy, Docker Compose, readiness checks and scripted PostgreSQL backup verification |

~~~mermaid
flowchart LR
  UI["React storefront and dashboards"] -->|"HTTPS and JSON"| API["Spring Boot REST API"]
  API --> AUTH["Spring Security and role checks"]
  AUTH --> SVC["Catalog, order and account services"]
  SVC -->|"JPA and SQL"| DB[("PostgreSQL 17")]
  SVC --> MEDIA["Private photo storage"]
  SVC --> MAIL["Local mailbox or SMTP relay"]
~~~

### Database relationships

This subset shows the purchase path. The full schema also covers reviews, notifications, quotes, favourite farms, seasonal data and account recovery. [Database design and complete diagrams](DATABASE_DESIGN.md)

~~~mermaid
erDiagram
  USERS ||--o| CUSTOMER_PROFILES : holds
  USERS ||--o| FARMER_PROFILES : holds
  FARMER_PROFILES ||--o{ PRODUCTS : lists
  PRODUCTS ||--|| INVENTORY : tracks
  CUSTOMER_PROFILES ||--o{ ORDERS : places
  ORDERS ||--|{ ORDER_ITEMS : contains
  PRODUCTS ||--o{ ORDER_ITEMS : references
~~~

### Order workflow

~~~mermaid
flowchart LR
  A["Browse produce"] --> B["Build cart"]
  B --> C["Submit checkout with retry key"]
  C --> D{"Stock and coupon valid?"}
  D -->|Yes| E["Save order and update inventory atomically"]
  D -->|No| F["Keep cart and return a validation error"]
  E --> G["Growers fulfil their portions"]
  G --> H["Delivery unlocks customer review"]
~~~

### Authentication and API

Spring Security stores identity in an HttpOnly session cookie. Writes require a CSRF token. The production profile requires verified email and administrator TOTP, with one-use recovery codes. Password resets revoke prior sessions. Role checks and PostgreSQL ownership rules limit access to another account’s orders, notifications and other private records. [Security model](SECURITY.md)

The local API exposes **92 operations** across accounts, catalog, inventory, checkout, delivery, discovery, promotions and administration. Swagger is available in loopback development. Start the lab and open [Swagger UI](http://127.0.0.1:8182/swagger-ui/index.html) or the [OpenAPI document](http://127.0.0.1:8182/v3/api-docs). The API guide shows how to retain the session cookie and send CSRF headers for writes. [API contract](API_SPECIFICATION.md)

<a name="writable-local-marketplace"></a>
<a name="windows-quick-start-on-the-prepared-workstation"></a>

## Quick start

**Prerequisites** · JDK 21, Maven 3.9, Node.js 24 and npm, plus Docker Compose v2 or a dedicated local PostgreSQL 17 database. Use Microsoft Edge for the default browser test configuration.

Run these commands in PowerShell on a fresh checkout. The password is generated locally and written into the ignored root environment file.

~~~powershell
git clone --branch v2 https://github.com/LeoriZZ/AgriConnect.git
Set-Location AgriConnect
node -e "const fs=require('node:fs'); const crypto=require('node:crypto'); const env=fs.readFileSync('.env.example','utf8'); fs.writeFileSync('.env',env.replace(/^POSTGRES_PASSWORD=/m,'POSTGRES_PASSWORD='+crypto.randomBytes(32).toString('hex')),{flag:'wx'})"
docker compose up -d --wait db
npm.cmd ci --prefix frontend
.\start-api.cmd lab
~~~

| Local service | Address |
| --- | --- |
| Marketplace | [127.0.0.1:5175](http://127.0.0.1:5175/) |
| API health | [127.0.0.1:8182/api/v1/health](http://127.0.0.1:8182/api/v1/health) |
| Swagger | [127.0.0.1:8182/swagger-ui/index.html](http://127.0.0.1:8182/swagger-ui/index.html) |

For an existing checkout, start its configured PostgreSQL instance and run the launcher from the repository root. Keep the app on loopback. The writable lab seeds 36 fictional products and generates separate accounts for the three roles. Read the generated sign-ins privately from `.local/agri_lab/credentials.json`. Development mail stays in `.local/agri_lab/mail/`. [Five-minute walkthrough](DEMO_GUIDE.md)

| Configuration | Purpose |
| --- | --- |
| [Root .env.example](.env.example) | Local PostgreSQL database, role, password, port and allowed development origins |
| [Frontend .env.example](frontend/.env.example) | Optional public API base URL override |
| [Operations .env.example](ops/.env.example) | Private production-profile rehearsal variables for host, database, SMTP and MFA |

For native PostgreSQL, create a dedicated database and role with schema creation rights, then set `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` and `POSTGRES_PORT` in the root `.env`. Skip the Compose command. The packaged app uses Flyway to initialize its schema. Keep credentials in ignored files or the service’s secret store. Stop the lab with Ctrl+C. `docker compose stop db` pauses the local database and retains its volume.

<a name="verify"></a>
<a name="automated-browser-tests"></a>

## Verification

The Phase 8 implementation passed **122 automated tests** with zero failures or skips. The hosted run also built the HTTPS stack and restored a PostgreSQL backup into an empty recovery database. [GitHub Actions](https://github.com/LeoriZZ/AgriConnect/actions/runs/50378030613) · [QA report](PHASE8_QA.md)

| Java and PostgreSQL | Frontend | Playwright |
| ---: | ---: | ---: |
| 74 | 33 | 15 |

Run the suites with local PostgreSQL available. Package Java before launching Playwright. The browser suite uses a disposable lab schema and can run alongside the normal lab.

~~~powershell
Push-Location backend
mvn.cmd -B -ntp "-Dtest=*Test,*IT" package
Pop-Location
Push-Location frontend
npm.cmd run lint
npm.cmd run typecheck
npm.cmd test
npm.cmd run build
npm.cmd run e2e
Pop-Location
~~~

Edge covered the full browser journeys. Firefox and WebKit each passed 25 public page and viewport combinations. The selected 27 axe scans reported zero violations. [Browser evidence](PHASE8_QA.md#browser-and-accessibility)

### Measured performance

The same machine and load procedure served 480 measured GET requests against 1,476 synthetic listings with six concurrent clients. Both runs had zero request errors.

| Measurement | Before | After |
| --- | ---: | ---: |
| Successful requests per second | 179.92 | 267.52 |
| 24-product listing p95 | 49.16 ms | 41.05 ms |
| Directory first-page p95 | 45.03 ms | 44.86 ms |

Throughput rose about 49% in this run. Browser paint was slower in five of six samples. Desktop marketplace LCP moved from 476 ms to 608 ms locally. [Benchmark method and full measurements](PHASE8_QA.md#performance)

## Engineering decisions

| Challenge | Implemented solution |
| --- | --- |
| Simultaneous checkout and stock edits | Lock affected listings in a stable order and use a retry key to avoid duplicate orders. Save price snapshots, inventory changes and order lines in one transaction. [OrderService](backend/src/main/java/in/agriconnect/market/OrderService.java) |
| Different growers in the same purchase | Return each farmer’s own order lines and subtotal without exposing the buyer’s address. Use recorded delivery dates for sales periods. [MarketQueries](backend/src/main/java/in/agriconnect/market/MarketQueries.java) |
| Recovery and upload safety | Consume recovery proofs transactionally. Normalize uploads, reserve quotas under an ownership lock and keep pending files outside saved galleries. [AccountLinks](backend/src/main/java/in/agriconnect/market/AccountLinks.java) · [MediaService](backend/src/main/java/in/agriconnect/market/MediaService.java) |

Java OOP is visible in constructor-injected services and private account state, the abstract `RecordTime` base class for persistent records, and the `ImageStorage` interface with disk and cloud implementations. Purchase lines use an `ArrayList` and API errors are translated centrally. [Source references and viva examples](DEMO_GUIDE.md#java-concepts-to-point-out)

## Repository layout

~~~text
backend/          Java services, Flyway migrations and integration tests
frontend/         React app, browser journeys and benchmark scripts
docs/             Documentation index, gallery and phase screenshots
ops/              Private HTTPS rehearsal, database backup and restore
legacy/           Original Core Java mini-project snapshot
compose.yaml      Local PostgreSQL
compose.prod.yml  Isolated deployment rehearsal configuration
~~~

## Scope and limitations

The local demo simulates ordering and fulfilment. It does not collect payments or arrange delivery. Regional season data is guidance and current stock comes from each listing. The application uses single-instance session and rate-limit state. Live SMTP, optional Cloudinary verification, large-scale off-site recovery and physical-device accessibility testing remain release gates. Future improvements include a durable mail outbox, paginated farm filter metadata and production monitoring integrations. [Readiness and release gates](PRODUCTION_READINESS.md)

**Maintainer and commit author** · [LeoriZZ](https://github.com/LeoriZZ) · [Contributor history](https://github.com/LeoriZZ/AgriConnect/graphs/contributors)

[MIT License](LICENSE) · [Original Core Java project on main](https://github.com/LeoriZZ/AgriConnect/tree/main) · [Documentation index](docs/README.md)
