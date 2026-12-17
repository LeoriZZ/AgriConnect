# AgriConnect 2.0 · Phase 5 verification

**Local result · PASS on Windows, 17 December 2026.** The writable marketplace is ready for Phase 6 development on `v2`. This report covers the local application and isolated PostgreSQL tests. Public deployment and real payments are outside this phase.

## Start the marketplace

On the prepared workstation, open PowerShell and run the following if the lab is stopped.

~~~powershell
Set-Location D:\javam
.\start-api.cmd lab
~~~

Open [AgriConnect](http://127.0.0.1:5175/) when the launcher is ready. The [setup instructions](README.md#writable-local-marketplace) explain the database, generated logins and registration. Keep `.local\agri_lab\credentials.json` private. It contains the initial sign-ins only. Use separate browser profiles for the three roles. The Java API listens on loopback port 8182. Ctrl+C stops the app and leaves the local database running.

## Phase 4 audit

The starting revision was `90fc602`. The [Phase 4 browser review](PHASE4_QA.md) and the original integration checklist documented 49 connected operations out of 51. The existing backend suite passed 37 tests and the frontend suite passed 22 before the Phase 5 extensions. Lint, type checking and the production frontend build passed at baseline.

| Gap found | Phase 5 result |
| --- | --- |
| The populated preview had no writable accounts. The regular app required a new catalog. | An explicit lab mode runs both roles and an administrator against the same populated schema. Ordinary development and the read-only preview remain separate. |
| Galleries used a built-in library. Customers had no purchase feedback workflow. | Farmers can upload and manage photos. Delivered purchases unlock customer reviews. Public counts and averages exclude hidden reviews. |
| Farmers lacked the full stock threshold when editing and could be looking at stale quantities. | Owner-only thresholds, active counts, stock refresh, date filters and seven-day or six-month delivered revenue charts use database activity. |
| Hidden products dropped out of the public search. Farm search did not cover all pages. | Administrators can search farms across pages, retrieve hidden listings, restore products, moderate reviews and see delivered value. |
| The directory fetched each farm separately. Checkout fetched details again for cart lines. | A paged farm directory returns product samples. Cart responses include the visible listing metadata needed by checkout. |
| Browser checks relied on manual interactions. | Playwright covers multi-role journeys, security failures, race conditions and a real Java restart. |

The [page and endpoint inventory](FRONTEND_INTEGRATION.md) records source coverage. The automated journeys below exercise the critical paths. They do not exhaust every control, viewport and error combination.

## Marketplace and data boundaries

- The [launcher](frontend/lab.mjs) and [seed runner](backend/src/main/java/in/agriconnect/config/DemoSeed.java) use the opt-in `agri_lab` schema. The running UI returned HTTP 200, the API returned lab enabled and preview disabled, and public reads returned 36 products, six storefronts and six categories. Fictional inventory includes a sold-out listing. No orders, revenue, ratings or reviews are seeded.
- The lab provisions six approved growers, two buyers and an administrator. The fictional identities use ordinary password hashing, authentication, CSRF and permissions. The app shows a local demo banner. A marker prevents repeat initialization. New farmers still need approval. The launcher refuses to replace credentials for an existing lab.
- The [V4 migration](backend/src/main/resources/db/migration/V4__reviews_and_media.sql) adds `lab_marker`, `uploaded_images` and `product_reviews`. It enforces review uniqueness per customer and product, ratings of 1–5 and nonblank messages. It adds indexes for visible reviews and delivered purchases and extends audit targets to reviews. V1–V3 are unchanged.
- Fresh PostgreSQL schemas migrated through V4. Flyway validated the restarted schema at version 4. A separate upgrade check applied the V1–V3 SQL and original sample data, then V4 inside a fresh transaction. User count (8), products (36), inventory rows (36), sum of quantity fields (966.000 across mixed units) and photo references (23) matched before and after. The three new tables were empty. Rollback removed the test schema.
- [MediaService](backend/src/main/java/in/agriconnect/market/MediaService.java) decodes JPEG, PNG and WebP by content and renders fresh JPEGs. Limits are 5 MiB per file, 16 megapixels, 8,000 pixels per side and 1,600 pixels on the stored long edge. UUIDs replace client filenames. Listing writes enforce ownership. The editor offers progress, previews, alt text, removal and primary selection for up to eight photos.
- [ReviewController](backend/src/main/java/in/agriconnect/market/ReviewController.java) checks customer identity and delivered order lines. Customers can create, edit and delete their own feedback. Administrators can hide or restore it with a reason. The database and Java tests cover duplicate and out-of-range ratings, seller access, ownership and two reviewers changing the public average from 3.5 to 4.5 to 5, then no rating after both deletions.

## API changes

The live OpenAPI document exposed **62 operations**, up from 51. The browser code uses **60**. The readiness probe `GET /health` and alternate identity read `GET /auth/me` remain intentionally unused by the UI. Session restoration uses `GET /auth/session`. All paths below are relative to `/api/v1`. See the [API specification](API_SPECIFICATION.md#phase-5-media-discovery-and-moderation) for payloads and permissions.

| New operations | Purpose |
| --- | --- |
| `GET /environment` and `GET /farmers` | Local mode banner and paginated public farm directory |
| `POST /me/images` and `GET /media/{id}` | Upload and retrieve authorized gallery images |
| `GET /products/{id}/reviews` | Review page, eligibility, personal review and public totals |
| `POST`, `PUT` and `DELETE /me/reviews/{id}` | Customer writes using the product ID |
| `GET /admin/products` | Recover hidden listings |
| `GET /admin/reviews` and `PUT /admin/reviews/{id}/moderation` | Review queue and moderation by review ID |

Updated operations include listing reads with rating aggregates, owner views with private thresholds, cart reads and writes with listing details, inventory counts with active listings, administrator farm search and expanded marketplace metrics. Java still calculates prices, totals and inventory adjustments. The UI guards concurrent submissions and reuses a checkout key for an unchanged retry while the review page remains open.

## Final test results

| Check | Result | Evidence |
| --- | --- | --- |
| Java 21 and PostgreSQL | **43 passed**, 0 failed, 0 errors, 0 skipped | `mvn.cmd -B -ntp "-Dtest=*Test,*IT" package` succeeded. AccountIT 12, DemoAccessTest 3, FoundationIT 2, MediaTest 2, RulesTest 3, MarketplaceIT 14, ProductionIT 2, RestartIT 2, ReviewsIT 3. |
| Frontend | **25 passed**, 0 failed, 0 skipped | `npm.cmd test`, including photo rendering, genuine ratings and Indian date boundaries. |
| Static checks | **PASS** | `npm.cmd run lint` with warnings denied and `npm.cmd run typecheck`. |
| Production build | **PASS** | `npm.cmd run build` produced the Vite bundle. Java packaging also succeeded. |
| Playwright | **9 passed** | Five browser journeys and three HTTP reliability tests, then one browser and API test after a Spring restart. One worker, no retries. |
| Accessibility and layout | **PASS for tested views** | Six axe scans, 30 viewport checks and keyboard focus assertions. |
| Browser console | **PASS for monitored journeys** | Zero recorded page exceptions, console errors or warnings in the five main UI journeys. |

Use the [regression commands](README.md#verify) and [Playwright instructions](README.md#automated-browser-tests) to reproduce the runs. Browser tests use Edge, Vite on 5176 and the packaged Java API on 8183. The runner allocates a fresh `it_lab_` schema, generated credentials and a separate upload directory. It restarts Spring against that same schema for the last test, then removes its own test resources. Fault injection runs only in this disposable environment.

### Workflow evidence

| Workflow | Observations from the [browser tests](frontend/e2e/market.spec.mjs) and [reliability checks](frontend/e2e/reliability.spec.mjs) |
| --- | --- |
| A · Customer | Registered, signed in, filtered by category, sorted, paged, searched and opened a gallery. Wishlist and cart counts survived reload. Created an address, placed a ₹225 order, opened its history and verified stock changed from 3 to 2 kg. A second customer edited their profile, changed password, signed in again, edited an address, placed and cancelled a ₹300 two-farm order, verified both stock levels were restored, removed the address and signed out. |
| B · Farmer | Registered, submitted a storefront, uploaded WebP, edited a two-image gallery and saved a draft. Premature publishing returned 403. After approval, published, edited and changed stock from 6 to 3 kg. A sale triggered the 2 kg alert. Filtered received orders and advanced the sale through confirmation, preparation, shipping and delivery. The chart and sales API showed ₹225. |
| C · Administrator | Approved the new farm, checked marketplace totals, hid the listing, verified public 404 and restored it from the hidden queue. Searched for the buyer, suspended the account, observed 401 on the existing session, restored access and verified a new login. |
| D · Reviews | An early review returned 403. After delivery the customer posted five stars, received 409 on a duplicate and edited the rating to four. Hide and restore changed the public count from one to zero and back. |
| E · Access and uploads | Wrong role and missing CSRF returned 403. A forged image returned 400 and a file one byte over 5 MiB returned 413. A password change revoked a second session with 401. Actual session expiry is covered separately by `AccountIT.expiredSessionLosesAccess`. |
| E · Checkout | Two buyers raced for the last unit. One succeeded and one received 409. The losing cart became unpurchasable. A foreign order read returned 404. Replaying the winning key returned the same order ID and left stock at zero. Cancellation restored one unit. |
| E · Rollback | A temporary PostgreSQL trigger forced a late cart deletion failure. The expected constraint error produced 409. Order count and stock were unchanged and the buyer’s cart retained its item. |
| Restart | Found 37 products (36 fixtures plus one new listing), the photo, two remaining units, one review and the delivered order. The buyer then deleted the review and the farmer archived the listing. The public product read returned 404. |

## Responsive design and accessibility

Playwright checked the gallery editor, delivery checkout, seller analytics, product feedback, review moderation and administrator overview at **390, 768, 1024, 1440 and 1920 CSS pixels**. All 30 document-width checks passed. Visual review covered the screenshots below. Refinements included mobile gallery placement, accessible cart and photo labels, search state during pagination and stock refresh after a sale.

At 1440 px, axe returned no violations on those six views for the selected WCAG 2 A/AA, 2.1 A/AA and 2.2 AA tags. Tests used accessible names and roles, keyboard activation, initial dialog focus, Tab to the rating field, Escape and focus return. This is automated coverage with a desktop browser. Physical devices, other engines, manual screen-reader use and a full WCAG audit remain unverified.

## Performance observations

| Area | Phase 4 | Phase 5 |
| --- | --- | --- |
| Directory load | Source required one product page and six storefront reads for the original six farms. | Playwright recorded one `/farmers?page=0` request with seven farms. Each page includes up to 16 farms and three samples per farm. |
| Checkout | A product detail read per listing supplied cart metadata. | Playwright asserted zero individual product detail reads during the tested checkout. Farm labels can still require separate reads. |
| Main JavaScript chunk | 374.36 kB, 123.94 kB gzip | 378.57 kB, 125.18 kB gzip, an increase of 1.24 kB compressed. |
| Lazy workspace chunk | 454.58 kB, 129.31 kB gzip | 461.04 kB, 131.35 kB gzip, an increase of 2.04 kB compressed. |

Workspace searches wait 250 ms before applying text changes. Inventory includes the active count in one response. The media tests verified 1800 × 900 JPEG and PNG inputs became 1600 × 800 JPEGs. No production latency, throughput or large-catalog benchmark was performed.

## Screenshot gallery

These captures use fictional identities and records created during the isolated tests. A fresh lab has no activity until someone places an order.

![A two-farm checkout showing a ₹300 order](docs/phase5/multi-farm.jpg)

| View | Desktop | Mobile |
| --- | --- | --- |
| Farmer photo editor | [1440 px](docs/phase5/gallery-1440.jpg) | [390 px](docs/phase5/gallery-390.jpg) |
| Delivery and checkout | [1440 px](docs/phase5/delivery-1440.jpg) | [390 px](docs/phase5/delivery-390.jpg) |
| Sales analytics | [1440 px](docs/phase5/sales-1440.jpg) | [390 px](docs/phase5/sales-390.jpg) |
| Verified reviews | [1440 px](docs/phase5/reviews-1440.jpg) | [390 px](docs/phase5/reviews-390.jpg) |
| Review moderation | [1440 px](docs/phase5/moderation-1440.jpg) | [390 px](docs/phase5/moderation-390.jpg) |
| Administrator overview | [1440 px](docs/phase5/admin-1440.jpg) | [390 px](docs/phase5/admin-390.jpg) |

Additional captures show the [uploaded product](docs/phase5/product.jpg), [review form](docs/phase5/write-review.jpg) and [hidden listing recovery](docs/phase5/hidden.jpg).

## Remaining limits and Phase 6

- Local image storage was exercised end to end. The optional Cloudinary adapter was compiled without a live provider test. Its delivery URLs are public if known. Detaching a photo does not purge the stored file. Add retention, quotas and private delivery before public use.
- Sales use delivered lines grouped by original order date in India. Status tracking shows the current stage by farm. There is no timestamped shipping history, real payment or delivery service.
- The client gathers directory pages for filtering. Large histories, wishlists and reports still need scale testing. For a lost response followed by a page reload, check order history before retrying.
- Sessions and throttling state are process-local. A restart requires signing in again. See [security limitations](SECURITY.md#limitations-before-release) before any release.
- Phase 6 can build on the verified local workflows. Keep both the PostgreSQL regressions and browser suites as acceptance checks. The original `main` branch and Vercel deployment remain outside this change.
