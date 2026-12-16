# AgriConnect roadmap

Phase 1 is the scope of this branch today. The following phases describe intended delivery order. Each phase should ship a working path through the UI, API and PostgreSQL, with versioned migrations, tests, accessibility checks and revised documentation.

| Phase | Deliverables | Completion check |
| --- | --- | --- |
| 1 · Foundation | Spring Boot application, restricted public reads, category migration, API-backed produce guide, readiness, local setup and design system | Build both projects, migrate PostgreSQL and inspect the UI with real data |
| 2 · Accounts and trust | Secure registration, login and logout, customer and farmer profiles, authorization, saved addresses, admin user management and farmer verification | Prove account isolation, reject unverified seller actions and test session and CSRF controls |
| 3 · Catalog and farms | Dedicated farmer storefronts, product creation and editing, image uploads, inventory, low-stock alerts, harvest dates, freshness information and admin product moderation | Verified farmers manage only their own catalog. Validate image types and sizes, stock and moderation before publication |
| 4 · Discovery | Product details, search, advanced filters, seasonal produce, nearby farms, comparable prices per unit, favourite farmers, persistent wishlist and cart | Restore saved selections across logins. Test filters and distance privacy, including customers who decline location access |
| 5 · Orders | Checkout using saved addresses, coupon rules, immutable price records, farmer order management, notifications, customer tracking and history, farm-to-door provenance and verified purchase reviews | Pass concurrent checkout, cancellation, retry, multi-farmer visibility and review eligibility tests |
| 6 · Trade and insights | Bulk purchase requests and responses, farmer sales and revenue dashboards, admin marketplace analytics using Recharts | Reconcile charts with historical order lines, cancellations and discounts. Test role boundaries and provide tabular equivalents |

## Start Phase 2

Decide session lifetime, credential recovery and admin provisioning before introducing account endpoints. Define an explicit account and profile migration, update the [data model](DATABASE_DESIGN.md) and [API contract](API_SPECIFICATION.md), then add authorization tests before exposing protected UI. Keep both current public GET endpoints covered. Introduce later tables only with the workflows that require them.
