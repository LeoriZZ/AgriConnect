# AgriConnect 2.0 architecture

The modular monolith shares a PostgreSQL transaction across catalog, inventory and orders. The existing React shell still uses only categories and health. Phase 2 adds an HTTP API and development documentation. See the [Windows instructions](README.md).

~~~mermaid
flowchart LR
    UI[React produce guide] -->|Health and categories| Gate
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
| market | Product, cart, wishlist, order, farmer and inventory workflows, grouped by feature in controllers and services |
| config and validation | Origin checks, local OpenAPI metadata and transactional development seeding |
| security | Route policy, fixture allowlist and loopback checks |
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

## Trust boundaries

The default Spring profile is prod. The development launcher explicitly selects dev. Public reads are narrowly allowed. A private request requires the sole active profile dev, an explicit demo flag, a loopback bind, a local request and host, and a recognized fixture header. Services resolve an enabled demo account and check its profile. Sellers must be verified. All other routes are denied by default. Demo seeding is restricted to the dedicated demo schema or a generated test schema and skips databases with accounts.

Session creation is stateless. CSRF remains enabled with a narrow exception for valid local demo headers on the versioned API. CORS checks exact configured origins. Swagger UI and OpenAPI JSON require local demo mode. A local user can switch among demo aliases. Do not forward this port through a proxy or expose it publicly. The future authentication adapter must resolve a verified principal and replace fixture lookup and the CSRF exception before protected deployment.

## Frontend and operations

The unchanged `frontend/src` contains layouts, pages, features, components, hooks, services, types, utilities and local assets. A central API client validates JSON and aborts old requests. See the [design system](DESIGN_SYSTEM.md). The original project remains independent under legacy. Compose supplies a database for fresh checkouts. The prepared machine runs native PostgreSQL. Flyway owns schema changes and Hibernate validates them. Run all integration tests against a dedicated development database as described in the README.
