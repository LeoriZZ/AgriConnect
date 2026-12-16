# AgriConnect data model

## Phase 1 schema

[Flyway V1](backend/src/main/resources/db/migration/V1__create_categories.sql) creates **categories**, the only application table. Flyway maintains its own schema history. Hibernate validates mappings at startup.

| Column | PostgreSQL type | Rules |
| --- | --- | --- |
| id | bigint | Generated always as identity, primary key |
| slug | varchar(64) | Required, unique, lowercase alphanumeric segments separated by single hyphens |
| name | varchar(80) | Required, trimmed of surrounding spaces, nonempty, unique expression index on lower(name) |
| display_order | smallint | Required, unique and positive |

The migration inserts Vegetables, Fruits, Grains and Pulses in steps of ten. Gaps leave room for more entries. Apply new versioned SQL files in `backend/src/main/resources/db/migration` for subsequent changes. Keep applied migrations immutable. Verify both empty-database startup and upgrade from the previous release.

## Target relationships

Only categories exists today. Every other table below is a proposal for the [later phases](ROADMAP.md). Read each line from the owner to its dependants. Profile rows extend an account using its primary key.

~~~mermaid
erDiagram
    users ||--o| customer_profiles : has
    users ||--o| farmer_profiles : has
    users ||--o{ addresses : saves
    users ||--o{ notifications : receives
    customer_profiles ||--o{ favourite_farmers : follows
    farmer_profiles ||--o{ favourite_farmers : attracts
    farmer_profiles ||--o{ products : lists
    categories ||--o{ products : groups
    products ||--o{ product_images : illustrates
    products ||--|| inventory : tracks
    customer_profiles ||--o{ cart_items : owns
    products ||--o{ cart_items : selected
    customer_profiles ||--o{ wishlist_items : owns
    products ||--o{ wishlist_items : saved
    customer_profiles ||--o{ orders : places
    coupons o|--o{ orders : discounts
    orders ||--|| order_addresses : captures
    orders ||--|{ order_items : includes
    products ||--o{ order_items : references
    farmer_profiles ||--o{ order_items : supplies
    order_items ||--o| reviews : qualifies
~~~

## Proposed keys and constraints

Unless specified, use a generated bigint `id` primary key and required columns. References target the named table's primary key. Use timestamptz for instants and date for local harvest days. Enforce checks in PostgreSQL and mirror them with validation in Java. Add B-tree indexes on foreign keys where the key is not already a leading index column. Primary and unique constraints provide their own indexes.

| Table | Keys, relationships and validation | Additional access paths |
| --- | --- | --- |
| users | Unique index on lower(trim(email)), required password_hash, checked account status and admin flag default false. Verify email format and hash passwords in Java. | (status, created_at) for administration |
| customer_profiles | user_id PK and FK to users, nonblank display_name | Primary key lookup |
| farmer_profiles | user_id PK and FK to users, unique storefront_slug, nonblank farm_name and district, verification in pending/approved/rejected | (district, verification) |
| addresses | user_id FK to users, recipient, phone, line1, city, state and six-digit PIN required. Optional line2. Boolean is_default. | Partial unique index on user_id where is_default |
| favourite_farmers | Composite PK (customer_id, farmer_id) with FKs to the respective profiles | (farmer_id, customer_id) |
| products | farmer_id FK to farmer_profiles, category_id FK to categories, nonblank title, unit in kg/piece/bunch, positive unit_price, optional harvest_date, checked publication status. Keep seller and unit stable once listed. | (category_id, status, unit_price), (farmer_id, status), search index when query patterns are known |
| product_images | product_id FK to products, unique storage_key, alt_text, nonnegative position, unique (product_id, position) | Position zero is the lead image |
| inventory | product_id PK and FK to products, nonnegative available_qty and low_stock_threshold, updated_at. Create with product in one transaction. | Partial index on product_id where available_qty <= low_stock_threshold |
| cart_items | Composite PK (customer_id, product_id) with FKs to customer_profiles and products, positive quantity, updated_at | Customer prefix supports cart reads |
| wishlist_items | Same composite PK and FKs as cart_items, created_at | (customer_id, created_at) |
| coupons | Unique uppercase code, positive fixed INR discount, nonnegative minimum_spend, starts_at before ends_at, optional positive redemption_limit | Unique code lookup |
| orders | customer_id FK to customer_profiles, optional coupon_id FK to coupons, unique public_id UUID, unique (customer_id, idempotency_key), request_hash, placed_at, checked status, subtotal, discount and total | (customer_id, placed_at DESC), (status, placed_at) |
| order_addresses | order_id PK and FK to orders, immutable copy of validated recipient and delivery fields | Primary key lookup |
| order_items | order_id, product_id and farmer_id FKs to orders, products and farmer_profiles. Unique (order_id, product_id), positive quantity, captured title, unit, unit_price, line_subtotal, allocated_discount and checked fulfilment status | (farmer_id, fulfilment_status, order_id) |
| reviews | order_item_id unique FK to order_items, rating integer 1–5, bounded optional comment, created_at. Verify delivered state and customer ownership through the order. | Join to order_items by product_id for product reviews |
| notifications | user_id FK to users, type, nonempty message, created_at, optional read_at >= created_at | (user_id, created_at DESC) where read_at is null |

An account can own both profiles. Authorize each operation using the authenticated account, relevant profile and ownership. Admin assignment requires a privileged action. Restrict deletion of referenced products, accounts, coupons and orders. Archive listings to preserve history. Use cascading deletion only for disposable children such as unsaved cart entries. Order lines and delivery snapshots preserve what was agreed at checkout even when a listing or saved address changes.

## Monetary and quantity rules

Use PostgreSQL numeric(14,2) for INR and Java BigDecimal, with numeric(12,3) for quantities. Reject non-finite values, excessive scale, out-of-range results and fractional piece or bunch quantities. Multiply in full precision, then round each line to paise using HALF_UP. The subtotal is the sum of rounded lines. Constrain discount between zero and subtotal and require total = subtotal − discount. Allocate any order discount proportionally, distributing leftover paise by descending fractional remainder and product ID for ties. Verify the allocations sum exactly to the discount. Farmer revenue uses captured line values less allocated discounts.

## Planned transactional checkout

1. In one Spring transaction, lock the customer profile to serialize checkout and cart changes for that buyer. All cart writers must follow this rule. Look up the buyer's idempotency key first. Return the original order for a matching request hash, and reject a different request using that key.
2. Load cart lines, require a nonempty cart and verify address ownership. Lock products in ascending ID order followed by inventory rows in the same order with `SELECT ... FOR UPDATE`. Require all stock writers to use this order. Recheck listing status, seller, quantities and prices. Ask for renewed consent if the quoted price changed.
3. Lock the optional coupon row before checking dates, minimum spend and redemption limits. Compute the totals on the server. Insert one order per checkout, one delivery snapshot and a line per product. Each seller can access only their own lines. Derive the overall order state from line fulfilment.
4. For each line, update inventory with `SET available_qty = available_qty - :qty WHERE product_id = :id AND available_qty >= :qty`. Require exactly one updated row. Clear the purchased cart entries and commit. Any failure rolls back the entire order, coupon use and stock changes. Notify users only after a successful commit.
5. Test two customers competing for the last unit, duplicate retries, changed prices, coupon contention, failure on a later line and cancellation restoring inventory exactly once. Use separate connections to a real PostgreSQL database.
