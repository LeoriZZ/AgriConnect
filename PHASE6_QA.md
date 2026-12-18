# AgriConnect 2.0 · Phase 6 verification

**Local result · PASS on 18 December 2026.** All 94 automated tests passed. Phase 6 is ready for the next development phase. Production rollout and Phase 7 work remain outside this change.

## Launch on this workstation

~~~powershell
Set-Location D:\javam
.\start-api.cmd lab
~~~

If the application is already running, open [the marketplace](http://127.0.0.1:5175/) directly. [Setup and private sign-ins](README.md#writable-local-marketplace) explain the local accounts. The UI and [Swagger UI](http://127.0.0.1:8182/swagger-ui/index.html) both returned 200. The server reported writable lab mode, 36 products and 80 API operations. The [integration checklist](FRONTEND_INTEGRATION.md) maps 78 operations to frontend code. The health and alternate identity reads remain API-only.

## Regression audit and results

The starting branch was `v2` at `903ac33`, following Phase 5 implementation `edb548d`. The original isolated baseline passed 43 backend, 25 frontend and nine Playwright tests. Review identified the existing order transaction, cart locks, authenticated roles, directory, product editor, dialog and chart components as reusable. The original catalog used harvest dates for seasonal suggestions and had no regional reference, quote or coupon system.

| Check | Final result | Coverage |
| --- | --- | --- |
| Java and PostgreSQL | **53 passed**, 0 failed, 0 errors, 0 skipped | Existing 43 plus 10 [agriculture integration tests](backend/src/test/java/in/agriconnect/AgricultureIT.java). Includes account, permission, session, production guard, upload, review, restart, order and stock regressions. |
| Frontend | **29 passed**, 0 failed, 0 skipped | Existing 25 plus [distance, scope, seasonal rollover and date tests](frontend/tests/agriculture.test.mjs). |
| Playwright | **12 passed**, 0 failed | Eight [UI journeys](frontend/e2e/market.spec.mjs), three [HTTP security and reliability tests](frontend/e2e/reliability.spec.mjs) and one browser/API test after restart. |
| Build | **PASS** | Java packaging, TypeScript, lint with warnings denied and production Vite build. |
| Layout | **85 checks passed** | 17 views × 5 viewport widths. No document-width overflow at 390, 768, 1024, 1440 or 1920 CSS pixels. |
| Accessibility | **17 axe scans passed** | Zero reported violations across the sampled desktop states with WCAG 2 A/AA, 2.1 A/AA and 2.2 AA tags. Browser tests also assert review dialog keyboard focus, Escape and focus return. |

The final backend command was `mvn.cmd -B -ntp "-Dtest=*Test,*IT" package` under `backend`. Frontend commands were `npm.cmd run lint`, `npm.cmd run typecheck`, `npm.cmd test`, `npm.cmd run build` and `npm.cmd run e2e`. See the [test setup](README.md#automated-browser-tests). The Java tests and Playwright runner used disposable schemas on real local PostgreSQL. Edge ran on a separate app instance on ports 5176 and 8183 with one worker and no retries. The intentional cart-clear failure produced a PostgreSQL warning in the test log. The monitored UI journeys recorded no unexpected console warnings, console errors or page exceptions.

## Observed workflows

- **Schema and restart.** Flyway applied one migration from V4 to V5 on the lab. Fresh test schemas also migrated through V5. [Six new tables](DATABASE_DESIGN.md#v5-agricultural-records) bring the total to 23 application tables. After restarting Java, the suite recovered the 36 original listings and one new listing, upload, stock, review, delivered order, favourite, accepted quote, coupon savings and read notifications.
- **Discovery.** January grain filtering found rice. Mango appeared as sold out in a matching harvest window. Location, produce and verification filters selected one farm. A test grower voluntarily supplied coordinates. The service rounded them, excluded the private address and the browser displayed about 11 km from the manually supplied test point. Following the storefront persisted. Repeated favourite writes produced one record.
- **Comparison and origin.** Two fictional Yelakki offers displayed ₹37.50 and ₹48 per 500 g. Robusta was excluded. The API rejects unsupported weights. The seller editor stored batch, storage, availability and growing notes. The product page showed the batch, origin, harvest age and seller attribution. Verification applies to the storefront.
- **Bulk.** A customer requested 60 kg and a farmer offered 50 kg at ₹65/kg. The customer accepted without changing inventory. Tests rejected foreign access, duplicate quotes and invalid transitions, exercised expiry, cancellation and withdrawal, and verified a retried request created only one farmer alert.
- **Promotion and checkout.** A farmer’s 10% code reduced ₹75 to ₹67.50. The stored ₹7.50 saving survived restart. The administrator created and paused a marketplace code and verified redemption and agreement metrics. Tests covered minimum eligible spend, farmer scope, percentage caps, fixed discounts, a zero floor, expiry, paused codes and replay. Two buyers competing for a single use produced one success and one 409. An injected late failure preserved stock, the inbox and the remaining use. The retry succeeded.
- **Notifications.** Events include checkout, farmer order, order status, stock threshold crossings, farm decisions, listing moderation and quote activity. The buyer opened an alert list, marked one read, then marked all read. A different account could not modify the recipient’s alert.
- **Calendar administration.** An administrator saved a temporary tomato window in the disposable schema. The test read it back from the public API. The writable lab retains its own reference data.

## Seasonal sources

The [reference migration](backend/src/main/resources/db/migration/V5__agriculture.sql) starts with 23 crop groups. Eleven have month guidance. The others are available for grouping and later calendar editing. These are state-level reference windows. District, cultivar, irrigation and weather can shift harvest timing. Month ranges combine reported crop cycles and do not certify freshness, yield or current inventory. The site requires no external data connection.

| Source | Interpretation for Karnataka |
| --- | --- |
| APEDA Farmer Connect [mango](https://farmerconnect.apeda.gov.in/Home/Seasonfavorites?CropID=9), [guava](https://farmerconnect.apeda.gov.in/Home/Seasonfavorites?CropID=13), [grapes](https://farmerconnect.apeda.gov.in/Home/Seasonfavorites?CropID=10) and [sapota](https://farmerconnect.apeda.gov.in/Home/Seasonfavorites?CropID=15) | Selected peak windows in the Karnataka entries. Authorities can differ, for example the [NHB mango guide](https://nhb.gov.in/bulletin_files/fruits/mango/man004.pdf) describes a later harvest range. |
| APEDA [cauliflower](https://farmerconnect.apeda.gov.in/Home/Seasonfavorites?CropID=5) and [green peas](https://farmerconnect.apeda.gov.in/Home/Seasonfavorites?CropID=7) | Year-round regional windows, with local variability. |
| National Horticulture Board [pomegranate project report](https://nhb.gov.in/NHBDPR/Pomegranate_DPR.pdf#page=101) | Karnataka months marked for harvest across flowering cycles. |
| Directorate of Economics and Statistics [harvesting seasons](https://desagri.gov.in/wp-content/uploads/2021/04/Appendix.pdf#page=7) and [Agricultural Statistics at a Glance 2023](https://nccd.gov.in/uploads/Agricultural_Statistics_at_a_Glance_2023_64c3ac54bf.pdf#page=450) | Ragi, paddy, bajra and wheat. Partial months rounded to whole months. Grain windows refer to crop harvest, independent of storage or milling. |

Administrators can update the months and record a source for each existing group. Group and variety labels for fictional listings are demonstration data. New live listing details come from the grower.

## Visual and performance review

The initial browser run exposed insufficient contrast on the selected month under the pointer and the checkout Apply button, plus an ambiguous crop label in the administrator test. The final pass corrected these, separated the bell from the wordmark on narrow screens and stacked the bulk form labels. Desktop and mobile images were inspected after the fixes.

| Vite JavaScript | Baseline gzip | Phase 6 gzip | Change |
| --- | ---: | ---: | ---: |
| Main entry | 125.18 kB | 126.16 kB | +0.98 kB |
| Lazy workspace | 131.35 kB | 131.77 kB | +0.42 kB |

These are individual chunks, not total transfer sizes. Discovery, seasonal and trade views have their own lazy chunks. The browser recorded one farm directory request on shop entry and asserted zero per-product detail reads during checkout. The production frontend build finished in 1.54 s on this workstation. No load or production latency test was run.

## Screenshot gallery

The following 22 captures show isolated fictional test activity. A new lab has no orders, agreements or promotion usage until users create them.

![Seasonal calendar in the tested desktop browser](docs/phase6/calendar-1440.jpg)

| View | 1440 px | 390 px |
| --- | --- | --- |
| Homepage | [Desktop](docs/phase6/home-1440.jpg) | [Mobile](docs/phase6/home-390.jpg) |
| Seasonal calendar | [Desktop](docs/phase6/calendar-1440.jpg) | [Mobile](docs/phase6/calendar-390.jpg) |
| Grower discovery | [Desktop](docs/phase6/discovery-1440.jpg) | [Mobile](docs/phase6/discovery-390.jpg) |
| Price comparison | [Desktop](docs/phase6/comparison-1440.jpg) | [Mobile](docs/phase6/comparison-390.jpg) |
| Farm to door | [Desktop](docs/phase6/origin-1440.jpg) | [Mobile](docs/phase6/origin-390.jpg) |
| Bulk enquiry | [Desktop](docs/phase6/request-1440.jpg) | [Mobile](docs/phase6/request-390.jpg) |
| Farmer quotation | [Desktop](docs/phase6/quotation-1440.jpg) | [Mobile](docs/phase6/quotation-390.jpg) |
| Promotion management | [Desktop](docs/phase6/promotions-1440.jpg) | [Mobile](docs/phase6/promotions-390.jpg) |
| Discounted checkout | [Desktop](docs/phase6/coupon-1440.jpg) | [Mobile](docs/phase6/coupon-390.jpg) |
| Activity inbox | [Desktop](docs/phase6/notifications-1440.jpg) | [Mobile](docs/phase6/notifications-390.jpg) |
| Calendar administration | [Desktop](docs/phase6/reference-1440.jpg) | [Mobile](docs/phase6/reference-390.jpg) |

## Limitations

- No hardware testing, cross-engine certification, manual screen-reader audit or complete WCAG assessment. Tests used Edge viewport emulation.
- Only farms with published products appear in the public directory. Public selling already requires approval. Location sorting needs opt-in points and shows approximate straight-line distance. The browser loads all directory pages for filtering.
- Crop coverage is intentionally limited. Classification and matching variety rely on accurate seller input. Bunches and pieces have no inferred weight. No external price trends, organic certification or freshness scores.
- Quotes support one offer per request. Accepted agreements await fulfilment and do not create purchases. No payments or logistics. One coupon per order, with redemptions retained after cancellation. Inbox updates use navigation, focus and refresh.
- The local disk adapter was tested. Live Cloudinary verification and detached image cleanup remain open for the final audit. See [security limitations](SECURITY.md#limitations-before-release).
