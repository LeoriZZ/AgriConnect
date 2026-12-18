# Phase 8 frontend integration checklist

Run [the writable lab](README.md#writable-local-marketplace) and open [AgriConnect](http://127.0.0.1:5175/). The [Phase 6 report](PHASE6_QA.md) distinguishes source coverage from exercised workflows.

## Page coverage

- [x] **Home and introduction** · `#home` and `#about` show local imagery, category links, available produce, growers, harvest information and farmer registration.
- [x] **Marketplace** · `#shop` supports product-name search, category, price, farmer and availability filters, sorting, pagination and a mobile filter drawer. Search parameters remain in the URL.
- [x] **Discovery** · `#product/{id}` shows photos, price, unit, harvest date, quantity, related products and a link to the grower. `#farmers` and `#farm/{slug}` show public farm profiles and listings.
- [x] **Accounts** · `#login`, `#register`, `#register/farmer`, `#account/profile` and `#account/security` handle sign-in, registration, profile changes and password rotation. `#expired`, `#denied` and the unknown-page view provide recovery links.
- [x] **Customer** · `#account`, `#account/wishlist`, `#account/addresses`, `#account/orders` and `#account/orders/{uuid}` cover the overview, saved products, delivery addresses, history, per-farm timelines and eligible cancellations.
- [x] **Purchase** · The cart drawer, `#cart`, `#checkout` and `#confirmation/{uuid}` support quantity changes, removal, address selection, grouped review and a server-backed demonstration order. No payment is taken.
- [x] **Farmer** · `#farmer` with `/products`, `/inventory`, `/orders`, `/analytics` and `/storefront` covers listings, stock, fulfilment, sales and verification feedback.
- [x] **Administrator** · `#admin` with `/users`, `/farmers`, `/products` and `/reviews` covers metrics, account suspension and restoration, farm review and listing moderation. Decisions require reasons.
- [x] **Media** · The listing editor accepts photos, shows upload progress and previews, lets sellers edit alt text and choose the primary photo, and saves gallery changes.
- [x] **Feedback** · The product page shows eligible actions and verified reviews. Public cards show actual aggregates. Administrators hide and restore feedback with a reason.

## Connected operations

Paths are relative to `/api/v1`. The React app calls 86 of the 92 method and path pairs in the [API reference](API_SPECIFICATION.md). The count below measures source coverage. It does not represent the number of browser tests.

| Area and source | Operations | Count |
| --- | --- | ---: |
| [Catalog](frontend/src/features/catalog) and [home](frontend/src/pages/HomePage.tsx) | GET `/categories`, `/products`, `/products/{id}`, `/farmers/{slug}`, `/farmers/{slug}/products` | 5 |
| [Session client](frontend/src/services) and [settings](frontend/src/features/auth/AccountSettings.tsx) | GET `/auth/csrf` and `/auth/session`. POST `/auth/register`, `/auth/login` and `/auth/logout`. PUT `/auth/password`. GET and PUT `/me/profile`. POST `/auth/resend`, `/auth/verify`, `/auth/forgot`, `/auth/reset` | 12 |
| [Cart and wishlist](frontend/src/hooks/useShop.tsx) | GET and DELETE `/me/cart`. POST, PUT and DELETE `/me/cart/{productId}`. GET `/me/wishlist/ids` and `/me/wishlist/page`. PUT and DELETE `/me/wishlist/{productId}` | 9 |
| [Address book](frontend/src/features/buyer/Addresses.tsx) and [purchase requests](frontend/src/features/buyer/purchases.ts) | GET and POST `/me/addresses`. PUT and DELETE `/me/addresses/{id}`. PUT `/me/addresses/{id}/default` | 5 |
| [Checkout](frontend/src/features/buyer/Checkout.tsx) and [history](frontend/src/features/buyer/Orders.tsx) | GET `/me/orders/page` and POST `/me/orders`. GET `/me/orders/{id}`. POST `/me/orders/{id}/cancel` | 4 |
| [Storefront](frontend/src/features/workspace/Storefront.tsx) and [listings](frontend/src/features/workspace/Listings.tsx) | GET and PUT `/me/farm`. GET and POST `/me/products`. PUT and DELETE `/me/products/{id}`. PUT `/me/products/{id}/publication` and `/me/products/{id}/stock` | 8 |
| [Farmer overview](frontend/src/features/workspace/Farmer.tsx), [inventory](frontend/src/features/workspace/Listings.tsx) and [fulfilment](frontend/src/features/workspace/Orders.tsx) | GET `/me/inventory`, `/me/inventory/low`, `/me/sales` and `/me/received-orders/page`, `/me/received-orders/analytics`. PUT `/me/received-orders/{id}/status` | 6 |
| [Administration](frontend/src/features/workspace/Admin.tsx) | GET `/admin/metrics`, `/admin/users` and `/admin/farmers`. PUT `/admin/users/{id}/status`, `/admin/farmers/{id}/verification` and `/admin/products/{id}/moderation` | 6 |
| [Environment banner](frontend/src/App.tsx) and [directory](frontend/src/features/catalog/useFarms.ts) | GET `/environment`, `/farmers` and `/farm-options` | 3 |
| [Gallery](frontend/src/features/workspace/Uploads.tsx) and [photos](frontend/src/components/ProduceImage.tsx) | POST `/me/images`, GET `/media/{id}`, DELETE `/me/images/detached` through Products → Unused photos | 3 |
| [Reviews](frontend/src/features/catalog/Reviews.tsx) | GET `/products/{id}/reviews`, POST, PUT and DELETE `/me/reviews/{id}` | 4 |
| [Moderation queues](frontend/src/features/workspace/Admin.tsx) | GET `/admin/products`, GET `/admin/reviews`, PUT `/admin/reviews/{id}/moderation` | 3 |
| [Season and origin views](frontend/src/features/agriculture) | GET `/seasons`, `/harvest` and `/compare/{id}`. PUT `/admin/seasons/{crop}` | 4 |
| [Farm discovery](frontend/src/features/agriculture/Discover.tsx) | GET `/me/favourites`. PUT and DELETE `/me/favourites/{slug}` | 3 |
| [Bulk requests](frontend/src/features/agriculture/Trade.tsx) | GET and POST `/me/bulk`. PUT `/me/bulk/{id}/quote` and `/me/bulk/{id}/decision/{action}` | 4 |
| [Promotions](frontend/src/features/agriculture/Trade.tsx) and checkout | GET and POST `/me/promotions`. PUT `/me/promotions/{code}`. POST `/me/discount` | 4 |
| [Notifications](frontend/src/features/agriculture/Inbox.tsx) | GET and PUT `/me/notifications`. PUT `/me/notifications/{id}` | 3 |

The public routes `#seasons` and `#compare/{id}` complement the existing directory and product pages. Saved farms appear under `#account/farms`. Buyers and growers use their respective `/bulk` pages. Growers and administrators manage promotions in `/promotions` and administrators edit the calendar under `#admin/seasons`. Each role has a `/notifications` page linked from the bell.

Six API-only reads include the three legacy unpaged collections for wishlist, purchased and received orders, and the private operator snapshot. `GET /health` is a readiness probe. `GET /auth/me` returns a signed-in account, while the app uses `/auth/session` to restore the current visitor and `/me/profile` to edit their details.

## Integration boundaries and limitations

| Area | Current behavior | Remaining work |
| --- | --- | --- |
| Catalog | Categories come from the active database. Normal mode starts with four. The read-only and writable demo catalogs add herbs and spices and organic produce. The seasonal section selects in-stock listings matching the regional month. Individual harvest dates remain seller declarations. | Provide broader seasonal discovery if the catalog grows. A category name does not certify a farming practice. |
| Farmers | The directory returns visible farms with up to three product samples each, 16 farms per page. | The current page loads at most 16 sample galleries. Larger directories also fetch public metadata to keep distance calculations local. |
| Media and reviews | Authenticated upload, ordered galleries and moderated verified reviews are connected. | Legacy listings may use local illustrations. Manual cleanup protects saved references. Verify private CDN access before public release. |
| Cart and checkout | Prices, line subtotals, totals, availability and order IDs come from Java. Cart responses include public metadata and use a neutral fallback for withdrawn products. Unchanged retries reuse the idempotency key while the review page remains open. | After an interrupted request or page reload check order history before placing a new order. Cart contents reserve no stock. |
| Tracking and reports | Timelines show the current status by farm. Farmers receive only their own items and no buyer address. Sales charts group delivered portions by recorded delivery date in India. | A timestamped fulfilment history, live tracking, delivery logistics and payments require separate integrations. |
| Inventory | Seller responses include the private threshold for every listing. Refresh stock to reconcile new orders. | No push notifications. |
| Administration | Server-side account and farm search and dedicated hidden product and review queues support moderation recovery. | Audit records stay private. A time-series history is outside this phase. |
| Account lifecycle | Spring manages the session in an HttpOnly cookie. Changing the password signs the account out. | Verification and reset use private mail links. Admin sign-in prompts for TOTP or a recovery code after the password challenge. See [security limitations](SECURITY.md#limitations-before-release). |

## Isolated browser test environment

Use [the automated command](README.md#automated-browser-tests) for Playwright and axe. The alternative manual procedure below starts with a blank schema.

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
