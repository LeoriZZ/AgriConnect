# AgriConnect 2.0 architecture

AgriConnect runs as a React application and a Java service backed by PostgreSQL. Spring handles authentication, authorization and marketplace rules. A single transaction covers order creation, inventory deductions and cart clearing. See the [Windows instructions](README.md) and [frontend integration checklist](FRONTEND_INTEGRATION.md).

~~~mermaid
flowchart LR
    UI[React shop and role dashboards] -->|Credentialed HTTP| Gate
    Docs[Local Swagger UI or HTTP client] --> Gate
    subgraph Spring["Spring Boot 4.1.3 · Java 21"]
        Gate[Spring Security and CORS] --> MVC[REST controllers]
        MVC --> Services[Transactional services]
        Services --> Identity[CurrentActor]
        Services --> Repos[Spring Data JPA repositories]
        Services --> SQL[MarketQueries via JdbcClient]
        Repos --> Hibernate[Hibernate]
        Flyway[Flyway V1 through V6]
    end
    SQL --> DB[(PostgreSQL)]
    Hibernate --> DB
    Flyway --> DB
~~~

## Backend packages

The package root is `backend/src/main/java/in/agriconnect`.

| Package | Ownership |
| --- | --- |
| catalog | Existing Category entity, DTO, controller, service and repository |
| health | Readiness through a real category query |
| market | Product, cart, wishlist, order, farmer, inventory, account and admin workflows, grouped by feature in controllers and services |
| config and validation | Origin checks, local OpenAPI metadata and transactional development seeding |
| security | Session repository, per-request account checks, CSRF, role and environment policy |
| exception | Problem responses with general messages for unexpected errors |

In `market`, `MarketApi` and `AccountApi` define request and response records. Package-private entities and repositories keep persistence details inside the module. `CatalogService` manages product metadata, archive, stock, storefronts and reports. `BasketService` manages selections and delivery address reads. `OrderService` handles checkout and fulfilment. `Rules` owns arithmetic, measurement and state transitions. `MediaService` validates uploads and writes normalized JPEGs through `ImageStorage`. PostgreSQL stores ownership and gallery references. `ReviewController` checks delivered purchases and manages customer feedback and moderation.

Spring Data provides parameterized queries, entity graphs and specification-based pagination. Aggregate counts, delivered revenue and deterministic locks use JDBC on the same transactional datasource. Product images load in batches of 50. Order histories fetch lines and seller information together. Controllers receive DTOs built inside transaction boundaries. Open-in-view is disabled. Customer and seller history select ten scoped IDs before hydrating order graphs. Wishlist pages fetch twelve products. The heart indicator requests just IDs.

## Checkout

~~~mermaid
sequenceDiagram
    participant C as Customer
    participant O as OrderService
    participant DB as PostgreSQL
    C->>O: Address ID, optional coupon and idempotency UUID
    O->>DB: Lock customer and check existing key
    alt Matching replay
        O-->>C: Existing order
    else New checkout
        O->>DB: Check address ownership and list cart product IDs
        O->>DB: Lock products then inventory in ascending ID order
        O->>DB: Read current quantities, prices and availability
        O->>O: Validate and calculate each line
        O->>DB: Flush order, snapshots and inventory deductions
        O->>DB: Clear buyer cart
        DB-->>O: Commit or roll back all changes
        O-->>C: Order DTO or problem response
    end
~~~

Cart entries do not reserve inventory. All cart writes lock the buyer first. Inventory writers take the same product and inventory locks before materializing stock. Fulfilment and cancellation serialize on the order row. The [data model](DATABASE_DESIGN.md) describes status aggregation and retention.

## Authentication and authorization

~~~mermaid
sequenceDiagram
    participant UI as React
    participant S as Spring Security
    participant A as AuthController and AccountService
    participant DB as PostgreSQL
    UI->>S: GET /auth/csrf
    S-->>UI: Anonymous session and token
    UI->>S: POST /auth/login with CSRF
    S->>A: Valid request
    A->>DB: Read normalized account
    A->>A: Check rate limit and password
    A->>S: Replace anonymous session and save principal
    S-->>UI: Account DTO and new HttpOnly cookie
    UI->>S: GET /auth/session or protected request
    S->>DB: Check enabled, role and authentication version
    S->>S: Authorize route
    S-->>UI: Current account or authorized response
~~~

The session holds a small Identity. SessionCheck revalidates it before authorization. CurrentActor binds operations to the authenticated customer or farmer. AccountStore uses JDBC for SQL-level uniqueness and versioned password rotation. ProfileService serializes address writes on the buyer and farm edits on the farmer row. AdminService and AdminRepository change state and write audit rows in a single transaction. AdminSetup is a console runner. See [SECURITY.md](SECURITY.md) for access and deployment trade-offs.

The default profile is prod. The launcher explicitly selects loopback dev. Swagger is restricted to this development configuration. Optional demo mode uses separate seed data without interactive accounts. Tests generate random credentials for fixture identities inside disposable PostgreSQL schemas.

## Frontend

The Vite app starts at [main.tsx](frontend/src/main.tsx). [App.tsx](frontend/src/App.tsx) resolves the route, checks the required role and loads the catalog, customer pages or management workspace on demand. Hash routes keep product, storefront and account pages bookmarkable without server rewrite rules. Marketplace searches include the current filters, sort and page in the hash. Public pages and authenticated workspaces share navigation and [design tokens](DESIGN_SYSTEM.md).

| Source under `frontend/src` | Responsibility |
| --- | --- |
| `layouts/SiteLayout.tsx` and `pages/HomePage.tsx` | Navigation, search, account links, cart drawer, category links and discovery sections |
| `features/auth` and `utils/routes.ts` | Restore the account, show the relevant sign-in or access-denied screen, and edit profile or password |
| `services/api.ts`, `services/auth.ts` and `types/api.ts` | Credentialed requests, CSRF, typed contracts, error details and session lifecycle |
| `hooks/useApi.ts` | Load a resource, report loading or failure, allow retries and abort obsolete requests |
| `hooks/useShop.tsx` | Keep the current customer’s server-provided cart and wishlist in sync with buttons, counters and the drawer |
| `features/catalog` | Search, product gallery, related products, farm directory and storefronts |
| `features/buyer` | Address book, order review, confirmation, history, cancellation and per-farm status timelines |
| `features/workspace` | Listing and inventory editors, farmer fulfilment, sales charts and administrator actions |
| `components` | Shared controls, native dialogs, feedback and illustration lookup for WebP assets in `frontend/public` |

### Ownership and state

The frontend includes cookies on every API request and fetches a CSRF token before a write. A private resource returning HTTP 401 clears the current account and opens the expired-session page. A wrong password on the change-password form also returns 401, so the form checks the session before redirecting. Client route guards control which views render. Spring checks every protected request independently.

`ShopProvider` is keyed by account ID. Switching users discards the old account’s UI state. The server persists the cart, wishlist, delivery addresses and orders. The browser keeps only the current view and in-progress form values in memory. On checkout it submits the address ID, optional coupon and an idempotency key. The key is reused for an unchanged review during a retry on that page. After a reload or uncertain response, check order history before placing another order.

### Data presentation

[Farm discovery](frontend/src/features/catalog/useFarms.ts) requests pages of 16 public farms. Each page includes up to three recent listings per farm. A lateral SQL query selects IDs and a batch read loads the products. The client shares the first page. For larger directories it reads filter metadata separately and fetches galleries for the current selection. Location sorting stays in the browser. Cart lines now carry the public listing's quantity, farmer slug and first photo. Withdrawn lines retain their totals and receive null listing metadata.

The farmer overview reads inventory and delivered sales reports. PostgreSQL groups delivered portions by their recorded delivery date in India and other statuses by placement date. Older undated deliveries count toward lifetime results only. The report includes six calendar months of buckets and the five best sellers. The public verification label comes from the storefront response. The API computes public review counts and averages from non-hidden rows. Reviews use delivered order items to authorize writes. The SPA displays per-product reviews without customer identifiers.

### Photos and reviews

[MediaService](backend/src/main/java/in/agriconnect/market/MediaService.java) uses ImageIO, including the TwelveMonkeys WebP reader. Each decoded upload is rendered into a new bounded RGB image. Storage receives only a generated ID and JPEG bytes. [ImageStorage](backend/src/main/java/in/agriconnect/market/ImageStorage.java) selects disk or Cloudinary. PostgreSQL keeps ownership and the ordered gallery. Image position zero is primary. Reviews use parameterized SQL in [ReviewController](backend/src/main/java/in/agriconnect/market/ReviewController.java). Moderation changes and audit inserts share a transaction.

### Lab lifecycle

[lab.mjs](frontend/lab.mjs) starts two loopback processes through one launcher, using separate database schemas, session cookie names and image directories for ordinary lab work and Playwright. The runner checks the environment and seed marker before exposing the UI. Production configuration cannot select this mode.

## Operations

The original project remains independent under `legacy`. Compose supplies a database for fresh checkouts. The prepared machine runs native PostgreSQL. Flyway owns schema changes and Hibernate validates them. Run integration tests against a dedicated development database as described in the [README](README.md#verify). Keep disposable authenticated browser accounts in a separate development schema from both normal accounts and `agri_demo`.

## Agricultural services

The [agriculture UI](frontend/src/features/agriculture) shares the existing session, request client, dialogs and product cards. The directory returns available categories and public fields. The browser filters those pages and calculates approximate great-circle distances on the device. No addresses are geocoded.

[DiscoveryController](backend/src/main/java/in/agriconnect/market/DiscoveryController.java) separates regional guidance from listing visibility. Comparison matches crop, trimmed case-insensitive variety and selling unit. Java normalizes kilogram prices to the requested weight with decimal arithmetic. Bunches and pieces retain their own units.

[BulkController](backend/src/main/java/in/agriconnect/market/BulkController.java) locks an owned request before changing state. One quotation row records the offer. Requests and quotes expire by date in India. Acceptance never calls checkout.

[Promotions](backend/src/main/java/in/agriconnect/market/Promotions.java) calculates a cart preview and recalculates during checkout. The order service locks the buyer, products and inventory before locking the promotion. A separate statement counts committed uses after acquiring the lock. Only eligible lines share the savings. Allocation uses remaining eligible subtotal and remaining discount at each step, preserving the total to the paisa. Seller and administrator revenue uses delivered line amounts after allocation.

[Inbox](backend/src/main/java/in/agriconnect/market/Inbox.java) writes alerts in the originating transaction. The UI refreshes the unread count on navigation, focus and relevant actions.

## Phase 7 runtime boundaries

The React entry uses local fonts and CSS keyframes. Home asks for four available listings and four seasonal matches. The header requests counts only. The chart library loads behind React Suspense on farmer overview or analytics. Product cards retain one shared directory request per page of farms. A fixed-height environment strip keeps the main navigation in place while session and environment reads finish.

[ProductionDatabase](backend/src/main/java/in/agriconnect/config/ProductionDatabase.java) checks the effective production datasource URL before Hibernate or Flyway connects. The [production profile](backend/src/main/resources/application-prod.yml) enables ECS console logs, compression above 2 KB for JSON and graceful shutdown. Hikari starts with one idle connection, a default maximum of ten and a three-second acquisition timeout.

[MediaService](backend/src/main/java/in/agriconnect/market/MediaService.java) records a pending upload before storage I/O. Successful writes make it attachable. The listing transaction locks its ownership row for share. Cleanup claims eligible rows under an exclusive lock, checks references in a fresh statement, then commits the pending state before deleting bytes. A failed external delete leaves a retryable, inaccessible key. See [V6](DATABASE_DESIGN.md#v6-photo-lifecycle).

## Phase 8 trust boundaries

~~~mermaid
flowchart LR
  B[Browser] -->|HTTPS| C[Caddy and Vite build]
  C -->|private network| J[Spring Security and controllers]
  J --> D[Transactional services]
  D -->|verified TLS| P[(PostgreSQL 17)]
  D -->|owner checked| I[(Private photos)]
  D -->|after commit| M[AccountMail]
  M -->|STARTTLS in prod| S[SMTP relay]
  M -->|dev only| L[Local mailbox]
  P -->|pg_dump| F[Checked archive]
  F --> R[(New recovery database)]
~~~

The browser submits password and second-factor proof together. No authenticated session is created on a challenge. [Operations](backend/src/main/java/in/agriconnect/health/Operations.java) generates new correlation IDs and counts throttles, failures and requests without storing bodies or URLs. Read-only public catalog projections join current stock, published review aggregates and photo arrays. The existing JPA specifications handle advanced filters and owner queries. No response cache can hide stock changes. See [release gates](PRODUCTION_READINESS.md).
