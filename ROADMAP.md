# AgriConnect roadmap

The local application now includes a public marketplace, customer account area and separate farmer and administrator workspaces. The [integration checklist](FRONTEND_INTEGRATION.md) records their API coverage. The writable local marketplace combines the catalog and all three account roles. See [Phase 5 QA](PHASE5_QA.md).

| Phase | Scope | Evidence or exit criteria |
| --- | --- | --- |
| 1 · Complete | Java 21 and Spring Boot, PostgreSQL, Flyway V1, React shell and design tokens | Compiling applications, health and category reads |
| 2 · Complete locally | V2 relational model, listing management, search, inventory, cart, wishlist, checkout, seller fulfilment, delivered revenue, demo fixtures and Swagger | PostgreSQL integration suite, concurrent purchase and cancellation, failure rollback, application restart |
| 3 · Complete locally | Customer and farmer registration, cookie sessions, CSRF, ownership, addresses, administrator provisioning, review and moderation, minimal React account controls | PostgreSQL regressions, session and production guard tests, role checks, browser registration and sign-in |
| 4 · Complete locally | Product discovery, gallery, storefronts, customer checkout and order tracking, seller inventory and fulfilment, Recharts analytics and administration | [Browser review at five widths](PHASE4_QA.md), TypeScript, lint, production build, 22 frontend tests and 37 backend tests passed |
| 5 · Complete locally | Writable isolated marketplace, photo uploads, verified ratings, moderation recovery and dashboard data | [Regression, Playwright, accessibility and restart evidence](PHASE5_QA.md) |
| 6 · Marketplace extensions | Consider saved farms, nearby discovery, unit-aware price comparisons, notifications and bulk trade | Define permissions, content review, location privacy, storage validation and performance limits before exposing new controls |

<a id="phase-5-priorities"></a>

The [Phase 4 handoff](PHASE4_QA.md#phase-5-handoff) informed the Phase 5 integration and test plan. See the [results and remaining limits](PHASE5_QA.md).

## Phase 6 planning

- Keep the isolated browser and Java suites as regression gates. Extend coverage to additional browsers, assistive technology and physical devices.
- Plan storage quotas and cleanup, private media delivery, growing order history pagination and reporting based on actual delivery timestamps.
- Evaluate new agriculture-specific features separately. No payment, messaging, recommendation or mapping services were introduced in Phase 5.

## Before public release

Plan and review HTTPS hosting, email verification, secure account recovery, stronger administrator protection, backups and production monitoring. Revisit payment and delivery integrations separately. The current order flow records purchases and updates stock without collecting payment. See the [security guide](SECURITY.md) for deployment limitations.
