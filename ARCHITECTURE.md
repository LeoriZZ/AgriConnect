# AgriConnect 2.0 architecture

Phase 1 has one React client, one Spring Boot application and one PostgreSQL database. The [Windows guide](README.md) describes both the prepared development environment and a fresh checkout.

~~~mermaid
flowchart LR
  Browser["Browser"] -->|HTML, JS, CSS and assets| UI["Vite dev server or static host"]
  Browser -->|"GET /api/v1/*"| Gate["Spring Security and CORS"]
  subgraph API["Java 21 · one Spring Boot process"]
    Gate --> HC["HealthController"]
    Gate --> CC["CategoryController"]
    HC --> Service["CategoryService"]
    CC --> Service
    Service --> Repo["CategoryRepository"]
    Repo --> ORM["Hibernate"]
    Migration["Flyway at startup"]
  end
  ORM --> DB[(PostgreSQL 17)]
  Migration --> DB
~~~

## Module boundaries

- `backend/src/main/java/in/agriconnect` is the application root. Each business module owns its persistence and exposes service methods. The health controller calls the catalog service so its probe exercises the actual database mapping.
- `catalog/controller` serves HTTP. `catalog/service` owns the read transaction, ordering request and mapping to `catalog/dto` records. `catalog/repository` exposes only a sorted lookup and a count. `catalog/entity` contains the JPA mapping. Hibernate's open-in-view mode is disabled. Controllers return detached values.
- `config` and `validation` bind and validate web properties at startup. `security` owns route permissions. `exception` maps application errors to safe HTTP responses. `health` owns the readiness contract.
- `frontend/src/main.tsx` mounts the shell. `layouts` owns navigation and service status. `pages` composes the landing page from `features/produce` and shared `components`. `hooks/useResource.ts` owns asynchronous UI states, `services/api.ts` owns HTTP and runtime shape checks, and `types` describes responses. `utils` supplies editorial copy and crop positions for local `assets`. See the [design system](DESIGN_SYSTEM.md).
- `legacy` is self-contained. Run it from its own directory. Its data, server and deployment files have no role in the new application.

## Request lifecycle

~~~mermaid
sequenceDiagram
  participant Page as CategoryGuide
  participant Client as API client
  participant MVC as Security and Spring MVC
  participant Catalog as Catalog service
  participant DB as PostgreSQL
  Page->>Client: Load categories
  Client->>MVC: GET /api/v1/categories
  MVC->>Catalog: listCategories()
  Catalog->>DB: Read via repository in display order
  DB-->>Catalog: Category rows
  Catalog-->>MVC: CategorySummary records
  MVC-->>Client: JSON array
  Client-->>Page: Validated array or error
~~~

## Operational decisions

1. A modular monolith keeps future checkout and stock writes inside one database transaction. Add feature packages with their own public service boundary when the [roadmap](ROADMAP.md) calls for them. The current UI needs only anchors and local component state.
2. Flyway owns DDL and seed data. Hibernate validates the migrated schema. A failed connection or migration prevents a normal startup. The [database design](DATABASE_DESIGN.md) distinguishes active tables from future proposals.
3. The current stateless API allows two public GET routes. Spring Security denies other application requests. CSRF protection remains enabled. There is no generated login user. Review the security policy when introducing identity and writes.
4. Dev binds Spring and Vite to loopback. Compose runs just PostgreSQL with a named volume. The prepared machine runs a native PostgreSQL process instead. Prod expects externally managed secrets, database connectivity, TLS termination, static hosting and routing for /api. No hosting changes are part of Phase 1.
5. Use the Spring Boot parent to align server dependencies and npm ci with the checked-in lockfile for the browser build. See the [API specification](API_SPECIFICATION.md) for compatibility and failure handling.
