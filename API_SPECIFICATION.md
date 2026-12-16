# AgriConnect HTTP API · Phase 2

Local base `http://127.0.0.1:8080/api/v1`. JSON bodies use Content-Type application/json. All amounts are INR. All requests use the methods below. GET and DELETE take no body. State-changing methods with no input also take no body.

## Access

Run `.\start-api.cmd demo` to enable the local fixture aliases and [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html). The [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs) includes parameters and DTO schemas. Both documentation paths are restricted to the loopback demo.

Public reads require no header. For `/me` use the `X-Demo-Actor` header with exactly one role alias from the following table. These aliases are deliberately public, local-only demonstration selectors. Never use real customer data. Full authentication is planned for Phase 3.

| Role | Alias |
| --- | --- |
| Customer | buyer-a or buyer-b |
| Farmer | grower-a through grower-f |

The server maps the alias to an enabled demo account. A farmer needs a verified farm. Default and production runs deny private access. An ID in a URL always identifies a resource. User IDs, farmer IDs and computed fields have no place in purchase bodies. Unknown JSON fields are rejected.

## Public reads

| Method | Path | Success |
| --- | --- | --- |
| GET | /health | 200 `{"status":"UP"}` after querying the category table |
| GET | /categories | 200 ordered array of slug and name |
| GET | /products | 200 paginated active listings |
| GET | /products/{id} | 200 listing by numeric ID |
| GET | /farmers/{slug} | 200 storefront with slug, farmName, district, verified and demo |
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
    "harvestDate": "2026-12-15", "availableQty": 45, "available": true, "archived": false,
    "images": [{"storageKey":"produce/tile-1","altText":"Farm Tomatoes"}],
    "createdAt":"2026-12-16T07:00:00Z", "updatedAt":"2026-12-16T07:00:00Z"
  }],
  "page": 0, "size": 1, "total": 1
}
~~~

## Farmer listings and reports

| Method | Path | Body and result |
| --- | --- | --- |
| GET | /me/farm | 200 own storefront. Use its slug in the public farm products path. |
| POST | /me/products | Listing with initialStock → 201 product |
| PUT | /me/products/{id} | Complete listing omitting initialStock → 200 product. Unit cannot change. |
| DELETE | /me/products/{id} | 204 archive. Previously ordered lines retain their snapshots. |
| PUT | /me/products/{id}/stock | Stock object → 200 product. Sets absolute quantities. |
| GET | /me/inventory | 200 counts for listings, inStock, lowStock and outOfStock |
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

Images is a required array of 0–8 entries. Each needs unique storageKey within the listing and nonblank altText, both at most 160 characters. Keys allow slash-separated ASCII alphanumerics, underscores and hyphens with an optional png, jpg, jpeg or webp extension. The key `produce/tile-N` references tile 1–16 in the local 4×4 sheet in reading order. No file upload occurs.

## Customer purchases

| Method | Path | Body and result |
| --- | --- | --- |
| GET | /me/addresses | 200 owned addresses with id, primary and address fields |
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

## Fulfilment rules

Each seller advances all their lines together through PENDING → CONFIRMED → PREPARING → SHIPPED → DELIVERED. Cancellation is permitted before shipping. CANCELLED and DELIVERED are terminal. An order shows the least advanced active stage or CANCELLED if all lines are cancelled. Total preserves the original amount and activeTotal excludes cancelled lines. Farmer totals include only that farm. Sales sum delivered line snapshots, before any future discounts or fees.

## Errors

| Status | Handling |
| --- | --- |
| 400 | Invalid JSON, field values, price bounds or unit. Validation responses can include an errors array. |
| 403 | Unavailable fixture, wrong role, disallowed origin or denied path. CORS rejections may be plain text or hidden by the browser. |
| 404 | Missing, archived or inaccessible resource |
| 405 / 415 | Unsupported method or media type on an authorized route |
| 409 | Stock conflict, empty cart, replay mismatch, constraint conflict or invalid transition |
| 500 / 503 | Unexpected application failure or database unavailable |

Example problem response

~~~json
{"status":409,"title":"Conflict","detail":"Your cart is empty.","instance":"/api/v1/me/orders"}
~~~

Development CORS defaults to http://localhost:5173 and http://127.0.0.1:5173. The current frontend only calls health and categories. Its API client validates response shapes, supports cancellation and applies a ten-second timeout.
