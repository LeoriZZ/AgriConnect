# AgriConnect 2.0 architecture

The modular monolith shares a PostgreSQL transaction across catalog, inventory and orders. The React shell uses categories, health and session endpoints. Phase 3 adds an account boundary around the marketplace and private administrative services. See the [Windows instructions](README.md).

~~~mermaid
flowchart LR
    UI[React account and produce UI] -->|Credentialed HTTP| Gate
    Docs[Local Swagger UI or HTTP client] --> Gate
    subgraph Spring["Spring Boot 4.1.3 · Java 21"]
        Gate[Spring Security and CORS] --> MVC[REST controllers]
        MVC --> Services[Transactional services]
        Services --> Identity[CurrentActor]
        Services --> Repos[Spring Data JPA repositories]
        Services --> SQL[MarketQueries via JdbcClient]
        Repos --> Hibernate[Hibernate]
        Flyway[Flyway V1 and V2]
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

In market, `MarketApi` contains public request and response records. Package-private entities and repositories keep persistence details inside the module. `CatalogService` manages product metadata, archive, stock, storefronts and reports. `BasketService` manages selections and delivery address reads. `OrderService` handles checkout and fulfilment. `Rules` owns arithmetic, measurement and state transitions. `ImageStorage` is a future adapter boundary. Only metadata is stored today.

Spring Data provides parameterized queries, entity graphs and specification-based pagination. Aggregate counts, delivered revenue and deterministic locks use JDBC on the same transactional datasource. Product images load in batches of 50. Order histories fetch lines and seller information together. Controllers receive DTOs built inside transaction boundaries. Open-in-view is disabled. Histories and wishlists still need pagination before large-scale use.

## Checkout

~~~mermaid
sequenceDiagram
    participant C as Customer
    participant O as OrderService
    participant DB as PostgreSQL
    C->>O: Address ID and idempotency UUID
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

## Frontend and operations

The `frontend/src` contains layouts, pages, features, components, hooks, services, types, utilities and local assets. A central catalog client validates JSON and aborts old requests. The typed auth client requests CSRF tokens for writes. AuthProvider restores the session on refresh and ProtectedRoute gates the temporary account dialog. See the [design system](DESIGN_SYSTEM.md). The original project remains independent under legacy. Compose supplies a database for fresh checkouts. The prepared machine runs native PostgreSQL. Flyway owns schema changes and Hibernate validates them. Run all integration tests against a dedicated development database as described in the README.
