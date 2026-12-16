# AgriConnect roadmap

The Phase 2 brief moved commerce services ahead of authentication. The active delivery order is below.

| Phase | Scope | Evidence or exit criteria |
| --- | --- | --- |
| 1 · Complete | Java 21 and Spring Boot, PostgreSQL, Flyway V1, React shell and design tokens | Compiling applications, health and category reads |
| 2 · Complete locally | V2 relational model, listing management, search, inventory, cart, wishlist, checkout, seller fulfilment, delivered revenue, demo fixtures and Swagger | PostgreSQL integration suite, concurrent purchase and cancellation, failure rollback, application restart |
| 3 · Authentication and trust | Secure registration, sign-in and logout, recovery, session and CSRF design, authorization, customer and farmer profile management, saved address editing, admin user management, farmer verification and product moderation | Replace fixture identities, verify cross-account and cross-role restrictions, provision administrators safely, test account lifecycle and production configuration |
| 4 · Premium frontend | Customer catalog, advanced filters, product detail, persistent cart and wishlist, checkout, tracking and history. Farmer storefronts, product editing, image uploads, stock alerts, order management and responsive dashboards | Connect real APIs, implement storage adapter and validation, review accessibility and mobile layouts, test customer and seller journeys end to end |
| 5 · Discovery and transparency | Seasonal produce, harvest freshness, nearby farms, price comparison, favourite farmers, farm-to-door provenance, verified purchase reviews, coupons and notifications | Privacy controls for location, accurate unit comparisons, review ownership and transactional discounts |
| 6 · Trade and analytics | Bulk requests, farmer sales and revenue analysis, admin marketplace analytics, accessible Recharts visualizations | Reconcile line snapshots with real reports, paginate growing histories and load-test critical paths |

## Phase 3 starting point

Start with the identity boundary in CurrentActor, DemoAccess and SecurityConfig. Introduce a separate migration for real account credentials and permissions. Keep the public catalog readable, replace the development selectors with authenticated ownership, and test denial for disabled accounts and unverified farms. Preserve the checkout concurrency and restart tests. Production release remains a separate decision after security testing.
