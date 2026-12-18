# AgriConnect HTTP API

Default local base `http://127.0.0.1:8080/api/v1`. JSON bodies use Content-Type application/json. All amounts are INR. All requests use the methods below. GET and DELETE take no body. State-changing methods with no input also take no body.

The writable lab base is `http://127.0.0.1:8182/api/v1`. The OpenAPI description includes 92 operations. The SPA calls 86. Three legacy list reads remain for existing clients, alongside health, auth/me and operator diagnostics.

## Access and session lifecycle

Use [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) and [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs) only in loopback development. Start the standard launcher without arguments. Demo mode provides fictional read-only listings and disables registration. X-Demo-Actor has been retired. Use [SECURITY.md](SECURITY.md) for the authentication model, administrator creation and limitations.

1. Execute GET /auth/csrf. Retain the AGRISESSION cookie. For every POST, PUT or DELETE send the returned token in X-CSRF-TOKEN. Swagger supplies an input for this header.
2. Register a customer or farmer. Verify email in production. Sign in with POST /auth/login. The server discards the anonymous session and sets a new HttpOnly cookie. Obtain a fresh token after login. Keep one browser session per identity.
3. GET /auth/session restores the current account after refresh. For protected routes, expect 401 if the session is missing or revoked and 403 for an incorrect role or missing CSRF token.
4. POST /auth/logout invalidates the session. Request a new token for the next sign-in. Clients must include credentials on cross-origin requests.

| Method | Path | Body and result |
| --- | --- | --- |
| GET | /auth/csrf | Public, 200 object with token |
| POST | /auth/register | Dev returns 201 and an account. Production returns empty 202 for new and duplicate submissions. |
| POST | /auth/login | Email, password and optional factor. A valid first factor can return 409 requesting an authenticator or recovery code. Resubmit all fields for 200 and a new session. |
| GET | /auth/session | 200 account or 204 for a visitor |
| GET | /auth/me | Signed in, 200 account |
| POST | /auth/logout | CSRF required, 204 session ended |
| PUT | /auth/password | Signed in, currentPassword, password and confirmation → 204. Sign in again on every device. |
| GET | /me/profile | Any signed-in role, 200 own account |
| PUT | /me/profile | Any signed-in role, fullName and optional phone → 200 account. Omission clears phone. |

Registration example with placeholders. Replace the placeholders locally. Use an email you control for real accounts.

~~~json
{
  "fullName":"Sample Grower",
  "email":"grower@example.invalid",
  "phone":null,
  "role":"FARMER",
  "password":"<unique passphrase>",
  "confirmation":"<unique passphrase>"
}
~~~

Login accepts email, password and optional `factor` for admin sign-in. New passwords must match confirmation and have 15–128 characters. Names require 1–100 nonblank characters, email is trimmed, lowercased and limited to 254 characters, and optional phone accepts 10–15 digits with an optional leading plus. Use CUSTOMER or FARMER at registration. An ADMIN requires explicit console setup. Role, email, account status and verification fields cannot be changed through profile updates.

~~~json
{"id":42,"fullName":"Sample Grower","email":"grower@example.invalid","phone":null,"role":"FARMER","status":"ACTIVE","createdAt":"2026-12-16T10:00:00Z"}
~~~

## Administration

All routes in this section require ADMIN. List queries use page (default 0, maximum 100000) and size (default 20, range 1–50). Each mutation requires a nonblank reason up to 500 characters, stored with the action, actor, target and timestamp.

| Method | Path | Parameters and result |
| --- | --- | --- |
| GET | /admin/users | Optional q (email or name substring), role, status, page, size → 200 paged accounts with `demo=false`, including the lab’s sign-in accounts in lab mode |
| PUT | /admin/users/{id}/status | `{"status":"SUSPENDED","reason":"Pending review"}` or ACTIVE → 200 account. Admin targets are forbidden. |
| GET | /admin/farmers | q searches farmer, farm, city or district across pages. status defaults to PENDING, also APPROVED or REJECTED, page, size → 200 paged applications |
| PUT | /admin/farmers/{id}/verification | `{"decision":"APPROVED","reason":"Storefront reviewed"}` or REJECTED → 200 farm profile. Use farmer userId. |
| PUT | /admin/products/{id}/moderation | `{"hidden":true,"reason":"Review listing"}` or false → 204 |
| GET | /admin/metrics | 200 counts for accounts, pendingFarms, listings (unarchived) and orders, plus deliveredValue (INR, delivered lines), publishedReviews, hiddenListings, agreements, redemptions and seasonalCrops |

## Customer address writes

Only CUSTOMER may manage these resources. An address must have a recipient (100 characters maximum), line1 (180), city and state (80 each) and a six-digit PIN beginning with 1–9. The first address is primary. Deleting the primary selects the next saved address if available. Previous orders retain their original delivery snapshots.

| Method | Path | Body and result |
| --- | --- | --- |
| POST | /me/addresses | Address body → 201 address |
| PUT | /me/addresses/{id} | Full replacement address → 200 address |
| PUT | /me/addresses/{id}/default | No body → 200 primary address |
| DELETE | /me/addresses/{id} | 204 remove from saved addresses |

~~~json
{"recipient":"Sample Buyer","line1":"1 Market Road","city":"Mysuru","state":"Karnataka","pin":"570001"}
~~~

## Farmer profile and publishing

Only FARMER may use these routes and the listing and report operations below. Use GET /me/farm for the private profile, including userId, farmerName, slug, verification and reason. Contact preferences are NONE, EMAIL or PHONE. PHONE requires an account phone. All profile input fields are required. Name, description, location and specialties have limits of 100, 1200, 160 and 300 characters. City, district and state each allow 80. Do not include private details in public descriptions.

| Method | Path | Body and result |
| --- | --- | --- |
| PUT | /me/farm | Full farm profile → 200. Submits or resubmits for PENDING review. |
| GET | /me/products | Same query fields as public search → 200 own unarchived listings including drafts and moderated products |
| PUT | /me/products/{id}/publication | `{"published":true}` or false → 200 product. Publishing requires approval and no moderation block. |

~~~json
{"farmName":"Market Garden","description":"Seasonal vegetables","location":"Village road","city":"Mysuru","district":"Mysuru","state":"Karnataka","specialties":"Carrots and beans","contactPreference":"EMAIL"}
~~~

New listings from unapproved sellers start as drafts. Approved sellers create published products. The public catalog requires approval, active account, published state and a listing free of moderation or archive restrictions. A previously published listing can reappear when its seller regains approval. Moderation cannot be cleared through a farmer edit.

## Public reads

| Method | Path | Success |
| --- | --- | --- |
| GET | /health | 200 `{"status":"UP"}` after querying the category table |
| GET | /categories | 200 ordered array of slug and name |
| GET | /products | 200 paginated active listings |
| GET | /products/{id} | 200 listing by numeric ID |
| GET | /farmers/{slug} | 200 storefront with slug, farmName, district, verified, demo, description, city, state and specialties |
| GET | /farmers/{slug}/products | 200 products restricted to the path's farm |

Both product lists accept these optional query parameters. Archived products are excluded. Sort ties use descending product ID.

| Parameter | Meaning |
| --- | --- |
| q | Case-insensitive literal name substring, up to 120 characters |
| category, farmer | Exact slug, up to 64 characters. The storefront path takes precedence over farmer. |
| minPrice, maxPrice | Inclusive, nonnegative, up to 12 integer digits and two decimals. Minimum cannot exceed maximum. |
| available | true for positive stock, false for zero |
| sort | NEWEST (default), NAME, PRICE_ASC or PRICE_DESC |
| page, size | Zero-based page 0–100000, size 1–50. Defaults 0 and 20. |

Example `GET /products?q=tomato&category=vegetables&available=true&sort=PRICE_ASC&size=1`. IDs and times in examples are illustrative. Use the values returned by your database.

~~~json
{
  "items": [{
    "id": 12, "name": "Farm Tomatoes", "description": "Demo harvest. Winter picking, firm and ripe for sambar",
    "farmer": "kolar-valley-farm", "category": "vegetables", "unit": "KG", "price": 32.50,
    "harvestDate": "2026-12-15", "availableQty": 45, "available": true, "archived": false, "published": true, "moderated": false,
    "images": [{"storageKey":"produce/tile-1","altText":"Farm Tomatoes"}],
    "createdAt":"2026-12-16T07:00:00Z", "updatedAt":"2026-12-16T07:00:00Z"
  }],
  "page": 0, "size": 1, "total": 1
}
~~~

## Farmer listings and reports

| Method | Path | Body and result |
| --- | --- | --- |
| GET | /me/farm | 200 own private profile. Use its slug in the public farm products path. |
| POST | /me/products | Listing with initialStock → 201 product |
| PUT | /me/products/{id} | Complete listing omitting initialStock → 200 product. Unit cannot change. |
| DELETE | /me/products/{id} | 204 archive. Previously ordered lines retain their snapshots. |
| PUT | /me/products/{id}/stock | Stock object → 200 product. Sets absolute quantities. |
| GET | /me/inventory | 200 counts for listings, active, inStock, lowStock and outOfStock |
| GET | /me/inventory/low | 200 array of productId, name, unit, availableQty and lowStockThreshold. Includes zero stock. |
| GET | /me/sales | 200 deliveredOrders, deliveredLines and revenue for this farm |
| GET | /me/received-orders | 200 array of orders limited to the farm's lines, no buyer address |
| PUT | /me/received-orders/{id}/status | `{"status":"CONFIRMED"}` → 200 updated portion |

Example creation body

~~~json
{
  "name": "Market carrots",
  "description": "Winter roots from Kolar",
  "category": "vegetables",
  "price": 48.25,
  "unit": "KG",
  "harvestDate": "2026-01-12",
  "images": [{"storageKey":"produce/tile-8","altText":"Fresh carrots"}],
  "initialStock": {"availableQty":20.5,"lowStockThreshold":3}
}
~~~

Names and descriptions are required, with limits of 120 and 1500 characters. Use an existing category slug, a positive price with up to 12 integer digits and two fraction digits, and a non-future ISO harvest date. Use KG, PIECE or BUNCH. All quantities allow nine integer digits and three decimal places. Pieces and bunches must be whole. Stock and threshold may be zero. For a stock update send just `{"availableQty":18,"lowStockThreshold":3}`.

`images` is a required array of 0–8 entries. Each needs a unique `storageKey` within the listing and nonblank `altText`, both at most 160 characters. Keys allow slash-separated ASCII alphanumerics, underscores and hyphens with an optional png, jpg, jpeg or webp extension. The client maps `produce/tile-N` to the local 4×4 WebP sheets in reading order. Tiles 1–16 use `produce.webp` and 17–32 use `pantry.webp`. This convention applies to the UI. The reserved `uploads/` prefix requires a key previously uploaded by the same farmer. Saving the listing replaces the ordered references. The first image is primary.

## Phase 5 media, discovery and moderation

| Method | Path | Access and result |
| --- | --- | --- |
| GET | /environment | Public. Returns lab and preview booleans. |
| GET | /farmers | Public. Zero-based page, 16 entries per page, each with farm and samples. Only approved, enabled farms with visible listings qualify. |
| DELETE | /me/images/detached | Farmer and CSRF. Preview defaults to true and returns eligible count for one batch. Explicit `?preview=false` checks again and returns removed count. Maximum five, uploaded over 24 hours ago, owned and absent from every saved gallery. Storage interruption returns 409. Retry after restoring storage. |
| POST | /me/images | Farmer. CSRF-protected multipart/form-data, one file part named `file`. Returns 200 with `storageKey`. Accepts decodable JPEG, PNG and WebP up to 5 MiB and 16 MP, neither side above 8000 pixels. |
| GET | /media/{id} | UUID portion of a returned upload key. JPEG bytes for a public listing, its owner or an administrator inspecting a hidden listing. Otherwise 404. |
| GET | /admin/products | Administrator. Paged hidden non-archived products using the product search fields. Restore using the existing moderation PUT. |
| GET | /products/{id}/reviews | Public listing. Returns items, eligible, mine, reviewCount and averageRating. Zero-based page with 10 public reviews. The session controls eligibility and the optional personal review. |
| POST | /me/reviews/{id} | Customer. Product ID. JSON with integer `rating` (1–5) and nonblank `message` (up to 1200 characters). Requires a delivered purchase. Returns 204 or 409 for a duplicate. |
| PUT | /me/reviews/{id} | Customer. Product ID, same fields. Update own non-hidden review, 204. |
| DELETE | /me/reviews/{id} | Customer. Product ID. Remove own review, 204. |
| GET | /admin/reviews | Administrator. Zero-based page of ten reviews including hidden entries, with total. |
| PUT | /admin/reviews/{id}/moderation | Administrator. **Review ID**. Boolean `hidden` and nonblank `reason` up to 500 characters. Returns 204. |

Product responses include `reviewCount` and nullable `averageRating` (one decimal, public reviews only). The listing owner also receives `lowStockThreshold`. Inventory includes `active`. A cart line adds `listing` with name, farmer slug, category, live availability, quantity and the first image for public products. Withdrawn items have null listing metadata.

## Agricultural operations

All paths use `/api/v1`. GET requests return 200. These new writes return 204 except for the discount preview, which returns 200. Authenticated writes require CSRF. The [live development schema](http://127.0.0.1:8182/v3/api-docs) includes the request models.

| Method | Path | Contract |
| --- | --- | --- |
| GET | /seasons | Public crop, label, family, Karnataka months and reference. Empty months mean no calendar entry. |
| GET | /harvest | Public. Required month 1–12, optional family, crop, zero-based page and size (1–12, default 12). Up to 12 matching listings, in-stock first. |
| GET | /compare/{id} | Public matching crop, variety and selling unit. Optional grams=500 for KG only. Default 1000 retains base prices. Missing grouping returns an empty array. |
| PUT | /admin/seasons/{crop} | Administrator sends months (set of 1–12) and source (1–180 characters). An empty set clears guidance. |
| GET | /me/favourites | Customer’s visible followed farm slugs. |
| PUT, DELETE | /me/favourites/{slug} | Customer follows or unfollows. Repeat requests are safe. |
| GET | /me/bulk | Incoming farmer or outgoing customer requests. Zero-based page, 10 rows including quote terms and effective status. |
| POST | /me/bulk | Customer sends productId, quantity above one, needed (today or later), optional requirements and requestKey UUID for deduplication. |
| PUT | /me/bulk/{id}/quote | Owning farmer sends positive offered quantity and price per unit, availableOn, validUntil and optional notes. Both notes fields allow up to 500 characters. |
| PUT | /me/bulk/{id}/decision/{action} | Customer CANCEL while requested, ACCEPT or REJECT while quoted. Farmer WITHDRAW while quoted. Withdrawal records CANCELLED. |
| GET, POST | /me/promotions | Farmer’s own campaigns or administrator’s marketplace campaigns. Create with code, kind (FIXED or PERCENT), amount, minimum, optional cap, starts, ends and quota (1–1,000,000). |
| PUT | /me/promotions/{code} | Creator scope only. Required boolean query parameter active. |
| POST | /me/discount | Customer sends code only for a preview. Returns discount and total. No usage is consumed. |
| GET | /me/notifications | Signed-in account. Zero-based page, 10 messages, unread count and total. `countsOnly=true` returns an empty items array and both counts. |
| PUT | /me/notifications/{id} | Mark one owned message as read. |
| PUT | /me/notifications | Mark all owned messages as read. |

Dates are ISO local dates in India. Today ≤ validUntil ≤ availableOn ≤ needed. Open requests and offers become EXPIRED after their deadline. Invalid transitions return 409 and inaccessible records generally return 404. Accepted offers do not place orders.

Listing writes and reads support optional crop key, variety, growing, storage, expected and batch. Public storefronts include available categories, optional publicName and opt-in rounded latitude and longitude. Both coordinates must be supplied together or omitted. Private contact details remain separate.

## Customer purchases

These routes require CUSTOMER.

| Method | Path | Body and result |
| --- | --- | --- |
| GET | /me/addresses | 200 array of owned addresses. Each has id, primary and a nested address object containing recipient, line1, city, state and pin. |
| GET | /me/cart | 200 current cart |
| POST | /me/cart/{productId} | `{"quantity":0.5}` → 200 cart. Adds to any existing quantity. |
| PUT | /me/cart/{productId} | `{"quantity":1.25}` → 200 cart. Replaces the quantity, allowing increases and decreases. |
| DELETE | /me/cart/{productId} | 204 remove a line |
| DELETE | /me/cart | 204 clear all lines |
| GET | /me/wishlist | 200 array of saved product views, including any subsequently archived items |
| PUT | /me/wishlist/{productId} | 204 save once, repeat safely |
| DELETE | /me/wishlist/{productId} | 204 remove if present |
| POST | /me/orders | Checkout body → 200 order including on a matching retry |
| GET | /me/orders | 200 own history, latest first |
| GET | /me/orders/{id} | 200 own order by public UUID |
| POST | /me/orders/{id}/cancel | 200 cancel all remaining active lines if each permits cancellation |

Cart quantities must be positive. Use DELETE for removal. Availability is checked when changing quantity and again at checkout. Cart contents reserve no stock. A stale line can be displayed with purchasable false. The server calculates line subtotals from current prices, rounded half up to paise, and sums them.

~~~json
{"items":[{"productId":12,"name":"Farm Tomatoes","unit":"KG","quantity":2,"price":32.50,"subtotal":65.00,"purchasable":true}],"total":65.00}
~~~

Get an owned address ID first. Generate a new UUID for each checkout intent. For a network retry use the original key and address. A matching replay returns the previous order and leaves any new cart untouched. Reuse with a different address returns 409.

~~~json
{"addressId":1,"idempotencyKey":"b24754d5-b00c-448c-b08b-8957cd772fa1"}
~~~

Example response

~~~json
{
  "id":"cb7f7ba4-075c-44fc-9d83-7bd449f9e807",
  "createdAt":"2026-12-16T07:05:00Z",
  "items":[{"productId":12,"farmer":"kolar-valley-farm","name":"Farm Tomatoes","unit":"KG","quantity":2,"price":32.50,"subtotal":65.00,"status":"PENDING"}],
  "total":65.00,"activeTotal":65.00,"status":"PENDING",
  "delivery":{"recipient":"Demo buyer-a","line1":"Demo Road 1","city":"Bengaluru","state":"Karnataka","pin":"560001"}
}
~~~

Checkout accepts one optional `coupon` (3–24 uppercase letters, digits, underscores or hyphens). The retry key is bound to the same address and coupon. Server validation uses current eligible items and campaign limits. The buyer receives coupon and discount, net total and activeTotal. Order lines return the original price, allocated discount and net subtotal. Farmer responses exclude coupon codes and show only their own portion.

## Fulfilment rules

Each seller advances all their lines together through PENDING → CONFIRMED → PREPARING → SHIPPED → DELIVERED. Cancellation is permitted before shipping. CANCELLED and DELIVERED are terminal. An order shows the least advanced active stage or CANCELLED if all lines are cancelled. Total preserves the original amount and activeTotal excludes cancelled lines. Farmer totals include only that farm. Sales sum delivered line amounts after allocated discounts.

## Errors

| Status | Handling |
| --- | --- |
| 400 | Invalid JSON, field values, price bounds or unit. Validation responses can include an errors array. |
| 401 | Missing or revoked authentication, or incorrect credentials |
| 429 | Login or password verification throttled |
| 403 | Wrong role, invalid CSRF token, disallowed origin or denied path. CORS rejections may be plain text or hidden by the browser. |
| 404 | Missing, archived or inaccessible resource |
| 405 / 415 | Unsupported method or media type on an authorized route |
| 409 | Stock conflict, empty cart, replay mismatch, constraint conflict or invalid transition |
| 500 / 503 | Unexpected application failure or database unavailable |

Example problem response

~~~json
{"status":409,"title":"Conflict","detail":"Your cart is empty.","instance":"/api/v1/me/orders"}
~~~

Development CORS defaults to http://localhost:5173 and http://127.0.0.1:5173. The [frontend integration checklist](FRONTEND_INTEGRATION.md) maps the browser workflows to these operations and identifies API-only reads.

## Phase 8 additions

Every write still requires a session CSRF token. Account responses include `emailVerified`. Requests have a fresh `X-Request-ID` response header. Tokens and credentials belong only in POST bodies. The login challenge creates no authenticated session.

| Method and route | Input and behavior |
| --- | --- |
| POST /auth/resend and /auth/forgot | Public `email`. Empty 202 for eligible and unknown addresses, 429 when limited. |
| POST /auth/verify | Public `token` and registration `password`. Empty 204 on success. |
| POST /auth/reset | Public `token`, `password` and `confirmation`. Empty 204, all earlier sessions revoked. Invalid or expired proof returns 400. |
| GET /me/orders/page | Buyer. Zero-based `page` with 10 entries. |
| GET /me/received-orders/page | Seller. Ten per page. Optional `q`, `status`, `from` and `until` filter order ID or product, status and inclusive Indian placement dates. |
| GET /me/received-orders/analytics | Seller totals, pending count, dated status buckets and top five products. Lines expose nullable `deliveredAt`. |
| GET /me/wishlist/page and /me/wishlist/ids | Buyer. Twelve products per page or an array of product IDs for saved state. |
| GET /farm-options | Public storefront metadata without galleries. Existing GET /farmers also accepts up to 16 selected `slugs`. |
| GET /admin/operations | Admin only. Request, error and throttle counters, Hikari active, maximum and waiting counts, and disk usable bytes. |

Paged responses include `items`, `page`, `size` and `total`. Use [lab OpenAPI](http://127.0.0.1:8182/v3/api-docs) for DTO schemas.
