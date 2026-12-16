# AgriConnect roadmap

The API and account foundations are complete locally. Phase 4 connects the marketplace frontend.

| Phase | Scope | Evidence or exit criteria |
| --- | --- | --- |
| 1 · Complete | Java 21 and Spring Boot, PostgreSQL, Flyway V1, React shell and design tokens | Compiling applications, health and category reads |
| 2 · Complete locally | V2 relational model, listing management, search, inventory, cart, wishlist, checkout, seller fulfilment, delivered revenue, demo fixtures and Swagger | PostgreSQL integration suite, concurrent purchase and cancellation, failure rollback, application restart |
| 3 · Complete locally | Customer and farmer registration, cookie sessions, CSRF, ownership, addresses, administrator provisioning, review and moderation, minimal React account controls | PostgreSQL regressions, session and production guard tests, role checks, browser registration and sign-in |
| 4 · Premium frontend | Customer catalog, advanced filters, product detail, persistent cart and wishlist, checkout, tracking and history. Farmer storefronts, product editing, image uploads, stock alerts, order management and responsive dashboards | Connect real APIs, implement storage adapter and validation, review accessibility and mobile layouts, test customer and seller journeys end to end |
| 5 · Discovery and transparency | Seasonal produce, harvest freshness, nearby farms, price comparison, favourite farmers, farm-to-door provenance, verified purchase reviews, coupons and notifications | Privacy controls for location, accurate unit comparisons, review ownership and transactional discounts |
| 6 · Trade and analytics | Bulk requests, farmer sales and revenue analysis, admin marketplace analytics, accessible Recharts visualizations | Reconcile line snapshots with real reports, paginate growing histories and load-test critical paths |

## Phase 4 starting point

Reuse the credentialed API client, account context and role-based route foundation. Design customer, farmer and administrator journeys around real API responses. Include pending and rejected applications, unavailable inventory, account expiry and recovery from validation errors. Keep server-side ownership checks and checkout concurrency tests in place. Email verification, account recovery, stronger administrator protection and deployment testing remain separate work before public release.
