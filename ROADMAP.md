# AgriConnect roadmap

The local application now includes a public marketplace, customer account area and separate farmer and administrator workspaces. The [integration checklist](FRONTEND_INTEGRATION.md) records their API coverage. Phase 5 focuses on completing and verifying the journeys that cross roles and services.

| Phase | Scope | Evidence or exit criteria |
| --- | --- | --- |
| 1 · Complete | Java 21 and Spring Boot, PostgreSQL, Flyway V1, React shell and design tokens | Compiling applications, health and category reads |
| 2 · Complete locally | V2 relational model, listing management, search, inventory, cart, wishlist, checkout, seller fulfilment, delivered revenue, demo fixtures and Swagger | PostgreSQL integration suite, concurrent purchase and cancellation, failure rollback, application restart |
| 3 · Complete locally | Customer and farmer registration, cookie sessions, CSRF, ownership, addresses, administrator provisioning, review and moderation, minimal React account controls | PostgreSQL regressions, session and production guard tests, role checks, browser registration and sign-in |
| 4 · Complete locally | Product discovery, gallery, storefronts, customer checkout and order tracking, seller inventory and fulfilment, Recharts analytics and administration | [Browser review at five widths](PHASE4_QA.md), TypeScript, lint, production build, 22 frontend tests and 37 backend tests passed |
| 5 · Integration and verification | Exercise multi-role journeys against an isolated database, improve API coverage for discovery and administration, and harden error recovery | Reproduce approval through delivery, reconcile stock and revenue, check concurrent orders, stale listings, failed writes, retries and expired sessions |
| 6 · Marketplace extensions | Consider image storage, verified purchase reviews, saved farms, nearby discovery, unit-aware price comparisons, notifications and bulk trade | Define permissions, content review, location privacy, storage validation and performance limits before exposing new controls |

## Phase 5 priorities

1. Automate browser journeys across customer, farmer and administrator sessions. Include farm resubmission, revoked access, a multi-farm checkout, cancellation and delivery. Retain the Java concurrency, authorization and rollback tests.
2. Add a paginated public directory of approved farms and an administrator list of moderated products. Support server-side search across all farm review pages. Return the current stock alert threshold when editing any inventory row.
3. Reduce lookups by including safe display metadata on cart lines. Paginate growing histories and wishlists. Review retry handling across remounts and make order outcomes clear after a connection loss.
4. Check keyboard and assistive technology access, long names, multiple images, slow connections and representative touch devices. Compare charts with authoritative delivery reports and consider a delivery timestamp for reporting by fulfilment date.

## Before public release

Plan and review HTTPS hosting, email verification, secure account recovery, stronger administrator protection, backups and production monitoring. Revisit payment and delivery integrations separately. The current order flow records purchases and updates stock without collecting payment. See the [security guide](SECURITY.md) for deployment limitations.
