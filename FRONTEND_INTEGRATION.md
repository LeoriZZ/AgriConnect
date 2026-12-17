# Phase 4 frontend integration checklist

Use the [Windows launcher](README.md#windows-quick-start-on-the-prepared-workstation) and open [AgriConnect](http://127.0.0.1:5173/). A checked item below means the page and service call are present in the source. The [Phase 4 report](PHASE4_QA.md) records which workflows were exercised in the browser and which suites passed.

## Page coverage

- [x] **Home and introduction** · `#home` and `#about` show local imagery, category links, available produce, growers, harvest information and farmer registration.
- [x] **Marketplace** · `#shop` supports product-name search, category, price, farmer and availability filters, sorting, pagination and a mobile filter drawer. Search parameters remain in the URL.
- [x] **Discovery** · `#product/{id}` shows photos, price, unit, harvest date, quantity, related products and a link to the grower. `#farmers` and `#farm/{slug}` show public farm profiles and listings.
- [x] **Accounts** · `#login`, `#register`, `#register/farmer`, `#account/profile` and `#account/security` handle sign-in, registration, profile changes and password rotation. `#expired`, `#denied` and the unknown-page view provide recovery links.
- [x] **Customer** · `#account`, `#account/wishlist`, `#account/addresses`, `#account/orders` and `#account/orders/{uuid}` cover the overview, saved products, delivery addresses, history, per-farm timelines and eligible cancellations.
- [x] **Purchase** · The cart drawer, `#cart`, `#checkout` and `#confirmation/{uuid}` support quantity changes, removal, address selection, grouped review and a server-backed demonstration order. No payment is taken.
- [x] **Farmer** · `#farmer` with `/products`, `/inventory`, `/orders`, `/analytics` and `/storefront` covers listings, stock, fulfilment, sales and verification feedback.
- [x] **Administrator** · `#admin` with `/users`, `/farmers` and `/products` covers metrics, account suspension and restoration, farm review and listing moderation. Decisions require reasons.

## Connected operations

Paths are relative to `/api/v1`. The React app calls 49 of the 51 method and path pairs in the [API reference](API_SPECIFICATION.md). The count below measures source coverage. It does not represent the number of browser tests.

| Area and source | Operations | Count |
| --- | --- | ---: |
| [Catalog](frontend/src/features/catalog) and [home](frontend/src/pages/HomePage.tsx) | GET `/categories`, `/products`, `/products/{id}`, `/farmers/{slug}`, `/farmers/{slug}/products` | 5 |
| [Session client](frontend/src/services) and [settings](frontend/src/features/auth/AccountSettings.tsx) | GET `/auth/csrf` and `/auth/session`. POST `/auth/register`, `/auth/login` and `/auth/logout`. PUT `/auth/password`. GET and PUT `/me/profile` | 8 |
| [Cart and wishlist](frontend/src/hooks/useShop.tsx) | GET and DELETE `/me/cart`. POST, PUT and DELETE `/me/cart/{productId}`. GET `/me/wishlist`. PUT and DELETE `/me/wishlist/{productId}` | 8 |
| [Address book](frontend/src/features/buyer/Addresses.tsx) and [purchase requests](frontend/src/features/buyer/purchases.ts) | GET and POST `/me/addresses`. PUT and DELETE `/me/addresses/{id}`. PUT `/me/addresses/{id}/default` | 5 |
| [Checkout](frontend/src/features/buyer/Checkout.tsx) and [history](frontend/src/features/buyer/Orders.tsx) | GET and POST `/me/orders`. GET `/me/orders/{id}`. POST `/me/orders/{id}/cancel` | 4 |
| [Storefront](frontend/src/features/workspace/Storefront.tsx) and [listings](frontend/src/features/workspace/Listings.tsx) | GET and PUT `/me/farm`. GET and POST `/me/products`. PUT and DELETE `/me/products/{id}`. PUT `/me/products/{id}/publication` and `/me/products/{id}/stock` | 8 |
| [Farmer overview](frontend/src/features/workspace/Farmer.tsx), [inventory](frontend/src/features/workspace/Listings.tsx) and [fulfilment](frontend/src/features/workspace/Orders.tsx) | GET `/me/inventory`, `/me/inventory/low`, `/me/sales` and `/me/received-orders`. PUT `/me/received-orders/{id}/status` | 5 |
| [Administration](frontend/src/features/workspace/Admin.tsx) | GET `/admin/metrics`, `/admin/users` and `/admin/farmers`. PUT `/admin/users/{id}/status`, `/admin/farmers/{id}/verification` and `/admin/products/{id}/moderation` | 6 |

Two API-only reads remain available to other clients. `GET /health` is a readiness probe. `GET /auth/me` returns a signed-in account, while the app uses `/auth/session` to restore the current visitor and `/me/profile` to edit their details.

## Integration boundaries and limitations

| Area | Current behavior | Remaining work |
| --- | --- | --- |
| Catalog | Categories come from the active database. Normal mode starts with four. The separate demo catalog adds herbs and spices and organic produce. The seasonal section uses actual harvest dates from a sample of available listings. | Provide broader seasonal discovery if the catalog grows. A category name does not certify a farming practice. |
| Farmers | The directory gathers unique farm slugs from paginated public products and resolves public profiles. It omits farms without public listings. Verification follows the API response. | Add a paginated public farmer index to reduce reads. |
| Media and reviews | The editor stores up to eight image references and alt text. Local WebP illustrations can repeat across products. Generic farm imagery does not identify registered sellers. | Add validated storage for seller uploads and a verified-purchase review API before showing ratings or testimonials. |
| Cart and checkout | Prices, line subtotals, totals, availability and order IDs come from Java. The app resolves display metadata from public products, so withdrawn items may lack photos or a farm name. Unchanged retries reuse the idempotency key while the review page remains open. | Include public display fields in cart responses. After an interrupted request or page reload check order history before placing a new order. Cart contents reserve no stock. |
| Tracking and reports | Timelines show the current status by farm. Farmers receive only their own items and no buyer address. Sales charts group delivered orders by original order date in India. | A timestamped fulfilment history, live tracking, delivery logistics and payments require separate integrations. |
| Inventory | Only items returned by the low-stock feed include the current alert threshold. Quantity and threshold are both replaced on a stock update. | Include the threshold for every private inventory item. In the meantime, re-enter the desired threshold when the field is blank. |
| Administration | Application status filters run on the server. Farm text search applies to the current review page. Product moderation searches public listings. Keep the ID before hiding a listing so it can be restored. | Add server-wide farm search and a private hidden-listings view. There is no public audit-log feed. |
| Account lifecycle | Spring manages the session in an HttpOnly cookie. Changing the password signs the account out. | Email verification, recovery and stronger administrator authentication need server support. See [security limitations](SECURITY.md#limitations-before-release). |

## Isolated browser test environment

Use a dedicated development database or a disposable schema. Keep `agri_demo` read-only and separate from authenticated tests. On the prepared workstation, first follow the [quick start](README.md#windows-quick-start-on-the-prepared-workstation) to build the JAR and start PostgreSQL. Stop the normal API with Ctrl+C, leaving PostgreSQL running. Use a fresh PowerShell window for this example. The standard launcher overrides `DEV_SCHEMA`, so invoke the built JAR directly.

~~~powershell
Set-Location D:\javam\backend
$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:DEMO_MODE = 'false'
$env:DEV_SCHEMA = 'it_ui_' + [guid]::NewGuid().ToString('N')
Write-Output $env:DEV_SCHEMA
$java = '..\.local\jdk21.0.13_1\bin\java.exe'
$jar = 'target\agriconnect-2.0.0-SNAPSHOT.jar'
& $java -jar $jar --setup-admin --server.port=0
if ($LASTEXITCODE -ne 0) { throw 'Administrator setup failed.' }
& $java -jar $jar --server.port=8080
~~~

Record the generated schema name for cleanup. Enter a fresh administrator email and password at the prompts. Leave the UI on port 5173 and use a clean browser profile. Register test accounts in this schema through the UI. Stop the test API and close its PowerShell window when finished. The schema persists until the development database owner removes it. Restart `.\start-api.cmd` from the project root to return to normal mode.

## Browser checks

Use this procedure to check the integrated flows when making changes.

1. At 390, 768, 1024, 1440 and 1920 pixels, inspect navigation, hero crops, catalog cards, long product names, form controls, dashboards and tables. Check for horizontal overflow, clipped controls and unwanted layout shifts.
2. Search and filter, change the sort order, paginate, use browser history and open a product and storefront. Check empty results, sold-out items, loading failures and retry controls. Test keyboard focus, Escape and reduced motion.
3. Register a customer and farmer, refresh each session and attempt a protected route from the wrong role. Verify logout, password change and revoked sessions. Avoid entering real customer details.
4. Submit a farm, review it as an administrator, publish a product, change its stock and inspect the public listing. Test rejection, resubmission and approval. Check that pending farms and moderated products disappear from the public list.
5. Save and remove wishlist items. Change cart quantities, edit a delivery address and review products from multiple farms. Change stock concurrently, exercise the conflict path and inspect order history after a retry.
6. Place an order and compare the receipt with the server response. Check stock and cart changes. Test cancellation on an eligible order and deliver a separate order. Compare per-farm totals, seller charts and administrator metrics with backend data.
7. Check browser errors and warnings. Run the [frontend and backend commands](README.md#verify) and record test results separately from implementation coverage.
