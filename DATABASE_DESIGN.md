# AgriConnect PostgreSQL model

## Applied schema

[Flyway V1](backend/src/main/resources/db/migration/V1__create_categories.sql) creates categories and four baseline records. [V2](backend/src/main/resources/db/migration/V2__marketplace.sql) adds timestamps and twelve other tables. [V3](backend/src/main/resources/db/migration/V3__accounts_and_moderation.sql) extends these tables and adds admin_audit, bringing the total to 14 application tables at Phase 3. [V4](backend/src/main/resources/db/migration/V4__reviews_and_media.sql) brings the total to 17, including an environment marker. Flyway also maintains its schema history. In a fresh demo schema [seed.sql](backend/src/main/resources/demo/seed.sql) adds two categories, eight fictional users, their profiles, two addresses, 36 listings, stock and selected references to original image tiles.

~~~mermaid
erDiagram
    users ||--o| customer_profiles : extends
    users ||--o| farmer_profiles : extends
    users ||--o{ addresses : saves
    users ||--o{ admin_audit : performs
    users o|--o{ farmer_profiles : reviews
    farmer_profiles ||--o{ products : lists
    categories ||--o{ products : groups
    products ||--o{ product_images : illustrates
    products ||--|| inventory : tracks
    customer_profiles ||--o{ cart_items : owns
    products ||--o{ cart_items : selected
    customer_profiles ||--o{ wishlist_items : owns
    products ||--o{ wishlist_items : saved
    customer_profiles ||--o{ orders : places
    addresses ||--o{ orders : supplies
    orders ||--|| order_addresses : captures
    orders ||--|{ order_items : includes
    customer_profiles ||--o{ product_reviews : writes
    products ||--o{ product_reviews : receives
    farmer_profiles ||--o{ uploaded_images : owns
    products ||--o{ order_items : references
    farmer_profiles ||--o{ order_items : supplies
~~~

The audit table has a creation timestamp only. The following timestamp conventions apply to the original V1–V3 tables. All tables use bigint generated identity primary keys unless a shared key is listed below. Each has created_at and updated_at timestamps with time zone, database defaults and an update trigger. Profile phone, legacy credentials and review metadata can be absent. The service creates one inventory row per listing and one delivery snapshot plus at least one item per successful purchase.

| Table | Relationships and constraints | Indexes and access patterns |
| --- | --- | --- |
| users | Trimmed email, demo and enabled flags default false. Role, full name, optional phone, password hash, password change time and authentication version. | Unique lower(email) |
| customer_profiles | user_id shared PK and FK to users, nonblank display_name | Buyer lock and profile lookup |
| farmer_profiles | user_id shared PK and FK to users, unique lowercase slug, farm_name, district, location, city, state, description, specialties, contact preference, verification state and reviewer | (district, verified) |
| addresses | user_id FK to users, recipient, line1, city, state, six-digit PIN, is_default and deleted flags | user_id, partial unique default per owner, unique (id, user_id) for ownership FK |
| categories | Unique slug, nonblank trimmed name, unique positive display_order | Unique lower(name) |
| products | farmer_id and category_id FKs, nonblank name and description, positive price, unit KG/PIECE/BUNCH, non-future harvest date, published, moderated and archived flags | Category and farmer with archive flag, active price, lower(name) and newest indexes, unique (id, farmer_id) |
| product_images | product_id FK with cascade on physical deletion, storage_key, alt_text, position 0–7 | Unique position and unique key per product. The same artwork may illustrate different listings. |
| inventory | product_id shared PK and FK, nonnegative available_qty and low_stock_threshold | Partial index for stock at or below threshold |
| cart_items | FKs to customer_profiles and products, positive quantity | Unique (customer_id, product_id), product_id index |
| wishlist_items | FKs to customer_profiles and products | Unique (customer_id, product_id), product_id index |
| orders | Unique public UUID, customer_id FK, idempotency_key UUID, original total, composite (address_id, customer_id) FK prevents using another user's address | Unique key per customer, customer and descending time, address index |
| order_addresses | order_id shared PK and FK, copied recipient and delivery fields | Order lookup |
| order_items | order_id and farmer_id FKs plus composite (product_id, farmer_id) FK. Purchased name, unit, quantity, price, subtotal and checked status | Unique (order_id, product_id), (farmer_id, status, order_id), product_id |

Search uses literal case-insensitive substring matching. The ordinary name index does not accelerate every substring query. Revisit query plans on realistic volumes before adding specialized indexes. Foreign keys preserve purchase history. Listing deletion archives the product. Changes to saved addresses or live prices do not rewrite existing snapshots.

## Phase 5 additions

| Table | Constraints and lifecycle |
| --- | --- |
| product_reviews | Identity PK, customer and product FKs, unique pair, integer rating 1–5, nonblank message up to 1200 characters, hidden flag and updated_at. Public aggregates omit hidden rows. An indexed order item lookup establishes delivered eligibility in Java. |
| uploaded_images | Unique storage_key, owner FK to farmer_profiles, creation timestamp. Gallery positions reference local tile metadata or authorized uploads. Binary content lives outside PostgreSQL. |
| lab_marker | One true value as PK. The runner inserts it only after all writable demo fixtures have been provisioned. |

The audit target constraint now accepts REVIEW. Partial indexes support ratings and delivered-purchase checks. Deleting a review removes its content. Administrator decision records retain their target ID and reason.

## Phase 3 identity and audit invariants

- V3 preserves existing account IDs and profile keys. Migrated names and roles come from the existing profiles. Legacy identities without hashes cannot sign in. Demo accounts must have null hashes. New credentials use salted hashes. The existing enabled column maps to ACTIVE or SUSPENDED. Role is constrained to CUSTOMER, FARMER or ADMIN. Password changes and account state transitions advance auth_version.
- Verification is PENDING, APPROVED or REJECTED. A check keeps the verified flag consistent with APPROVED. The reviewer references users and the review reason and timestamp are retained. Resubmission clears the current review, while event history remains in admin_audit.
- Existing listings retain their previous publication state through the migration. The new default is draft. A seller cannot clear moderated through their own endpoints. Public listing indexes and account search and review indexes support the new filters.
- Deleted addresses remain linked to historical orders but cannot be primary or selected for new orders. Order delivery snapshots are separate.
- admin_audit uses a generated bigint key, actor_id FK, action, target_type, target_id, nonblank reason and created_at. Target IDs refer to the entity named by target_type. Indexes cover actor history and target history. No audit update or delete API exists.
- Browser sessions are intentionally process-local. No session table is required. Credentials, review status, marketplace data and audit records persist across restarts.

## Financial and inventory invariants

- INR amounts are numeric(14,2) and Java BigDecimal. Quantity is numeric(12,3). API validation rejects excess precision. PIECE and BUNCH require integers. Line calculations multiply at full precision and round HALF_UP to paise. The database checks subtotal = round(price × quantity, 2).
- Both the cart and checkout use current server prices. Checkout stores the original discounted sum and each line's historical price. A matching (customer, idempotency key) retry returns the original result for that address. A changed address or coupon conflicts. A new purchase needs a new key.
- Checkout locks the buyer profile before reading selected IDs. It acquires product locks in ascending ID order, then inventory locks in the same order. Stock updates, archive, edits and cancellation use the same product lock order. Cart validation reserves no stock. Hibernate applies the validated deductions inside a single transaction. A late cart-clear error rolls back the flushed order, address snapshot, items and inventory.
- Seller transitions and cancellation first lock the order row. Invalid transitions fail before restoration. An eligible cancellation restores only its active lines. A duplicate attempt cannot add stock a second time. The item status is authoritative. The API derives overall status and active total so a partial cancellation or delivery cannot overwrite another farmer's progress.
- Sales count distinct orders with delivered lines for that seller and sum only those line subtotals. Zero activity yields zero sales. There are no payment records.

## Environments and evolution

The normal launcher uses public. The optional demo launcher uses agri_demo, which persists between restarts. The seed transaction holds a users-table lock and runs only with an empty users table in an approved demo or test schema. Persisted edits and archives survive restart. Integration tests use a generated PostgreSQL schema and remove it after the class finishes. Applied migrations remain immutable. Hibernate validates the schema.

Explicit writable demo mode uses agri_lab. A first-run transaction converts only freshly generated fictional fixtures into ordinary password-hashed accounts and provisions a separate administrator. The runner checks the schema, existing users and initialization marker. It never refreshes these accounts on restart. A separate it_lab_ schema is created and removed per browser run.

## Planned extensions

V8 records delivery instants. A complete timestamped log of every status change remains future work. Keep applied migrations immutable.

## V5 agricultural records

[V5](backend/src/main/resources/db/migration/V5__agriculture.sql) adds six tables, bringing the application total to 23. Flyway history is separate.

| Table | Relationship and constraints |
| --- | --- |
| produce_groups | Stable crop key, unique label, family, integer months restricted to 1–12 and reference note. Empty months mean no guidance. |
| favourite_farms | Customer and farmer profile pair as primary key. |
| bulk_requests | Customer and product foreign keys, listing name and unit snapshots, quantity above one, date, requirements, status and unique customer/request UUID pair. Buyer and product indexes support both queues. |
| quotations | One row per request. Positive offered quantity and unit price, validity ending by the availability date, optional notes. |
| promotions | Unique code, optional farmer owner, fixed or percentage amount, eligible minimum, optional cap, inclusive dates, quota and active flag. A null owner means marketplace scope. |
| notifications | Recipient references users. Message, destination, creation time and read flag. Indexes support descending history and unread counts. |

Products add an optional crop foreign key, variety, growing methods, storage advice, availability text and batch. A partial index covers public comparisons. The farmer profile adds a separate public name and paired numeric coordinates at one decimal. The lab marker tracks one-time [fixture tagging](backend/src/main/resources/demo/crops.sql).

Orders with a coupon foreign key are the redemption ledger. A partial index supports counts. Cancellations preserve the original redemption. Each order stores its discount and each line stores a discount bounded by its gross subtotal. Previous orders default to zero discount. Quote expiry is derived at read and decision time.

## V6 photo lifecycle

[V6](backend/src/main/resources/db/migration/V6__media_lifecycle.sql) preserves all 23 tables. The new `uploaded_images.pending` flag defaults to false for existing rows. Pending rows cannot be attached or read. The `image_owner_age` index supports bounded owner-scoped scans. `gallery_storage_reference` supports the anti-join across all gallery states. A gallery storage key can also represent bundled artwork, so the ownership lock and reference check apply at the service boundary. Other database writers must follow the same protocol.

Eligibility uses the **original upload time**. After 24 hours an unattached key becomes eligible immediately upon removal from its last saved listing. No job runs automatically. Bytes and the database cannot commit atomically. A retry completes cleanup after an interrupted deletion. Keep the configured provider and its dedicated directory or cloud account stable across restarts.

## V7 and V8 · 26 application tables

~~~mermaid
erDiagram
  USERS ||--o{ ACCOUNT_LINKS : requests
  USERS ||--o| ADMIN_FACTORS : enrolls
  ADMIN_FACTORS ||--o{ RECOVERY_CODES : protects
  USERS ||--o| FARMER_PROFILES : operates
  FARMER_PROFILES ||--o{ UPLOADED_IMAGES : owns
  FARMER_PROFILES ||--o{ ORDER_ITEMS : delivers
  ORDERS ||--|{ ORDER_ITEMS : contains
~~~

[V7](backend/src/main/resources/db/migration/V7__account_safety.sql) adds nullable `users.email_verified_at`, one digest per user and purpose in `account_links`, encrypted seeds and the last accepted step in `admin_factors`, and hashed single-use `recovery_codes`. Earlier addresses start unverified. All three tables have foreign keys with cascading removal on deletion of their parent.

[V8](backend/src/main/resources/db/migration/V8__bounded_reads.sql) adds `order_items.delivered_at` and `uploaded_images.size_bytes`. Unknown historical dates remain null. Old images without measured sizes count as 5 MiB apiece against quotas. New normalized images count actual JPEG bytes. Pending and detached images count until cleanup succeeds. Each quota check locks the owning farm before insertion.

The new indexes serve recent wishes per buyer, descending purchase IDs per buyer, seller portions by order and recent public samples by farm. Page sizes are 10 orders, 12 saved products and 16 farm previews. Aggregates respect seller ownership and discount snapshots. V1 through V6 remain unchanged. Flyway history is excluded from application counts. Restore a consistent snapshot for rollback and preserve the MFA encryption key separately.
