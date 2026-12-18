# AgriConnect roadmap

The local application now includes a public marketplace, customer account area and separate farmer and administrator workspaces. The [integration checklist](FRONTEND_INTEGRATION.md) records their API coverage. The writable local marketplace combines the catalog and all three account roles. See [Phase 5 QA](PHASE5_QA.md).

| Phase | Scope | Evidence or exit criteria |
| --- | --- | --- |
| 1 · Complete | Java 21 and Spring Boot, PostgreSQL, Flyway V1, React shell and design tokens | Compiling applications, health and category reads |
| 2 · Complete locally | V2 relational model, listing management, search, inventory, cart, wishlist, checkout, seller fulfilment, delivered revenue, demo fixtures and Swagger | PostgreSQL integration suite, concurrent purchase and cancellation, failure rollback, application restart |
| 3 · Complete locally | Customer and farmer registration, cookie sessions, CSRF, ownership, addresses, administrator provisioning, review and moderation, minimal React account controls | PostgreSQL regressions, session and production guard tests, role checks, browser registration and sign-in |
| 4 · Complete locally | Product discovery, gallery, storefronts, customer checkout and order tracking, seller inventory and fulfilment, Recharts analytics and administration | [Browser review at five widths](PHASE4_QA.md), TypeScript, lint, production build, 22 frontend tests and 37 backend tests passed |
| 5 · Complete locally | Writable isolated marketplace, photo uploads, verified ratings, moderation recovery and dashboard data | [Regression, Playwright, accessibility and restart evidence](PHASE5_QA.md) |
| 6 · Complete locally | Seasonal discovery, location-aware directory, favourites, crop comparison, harvest notes, quotations, promotions and notifications | [Phase 6 evidence and gallery](PHASE6_QA.md) |
| 7 · Complete locally | Performance, responsive UI, security checks, media lifecycle, branch CI and release planning | [QA and measurements](PHASE7_QA.md) · [Readiness](PRODUCTION_READINESS.md) |
| 8 · Locally verified | Verification, account recovery, TOTP, scoped pages, reporting, storage quotas, monitoring, private deployment rehearsal and backup recovery | [Phase 8 QA](PHASE8_QA.md) · [Walkthrough](DEMO_GUIDE.md) |

<a id="phase-5-priorities"></a>

The [Phase 4 handoff](PHASE4_QA.md#phase-5-handoff) informed the Phase 5 integration and test plan. See the [results and remaining limits](PHASE5_QA.md).

## Release gates and future enhancements

See [production readiness](PRODUCTION_READINESS.md) for the live SMTP, optional cloud media, edge controls, device testing, retention, operational ownership and off-site restore gates. Further scaling work could paginate filter metadata and saved IDs, profile very large comparisons and move mail to a durable outbox. Preserve location privacy, seasonal provenance and the distinction between a quotation and an order.

Public deployment and any subsequent development phase require separate approval. Keep 1.0 and 2.0 independent.
