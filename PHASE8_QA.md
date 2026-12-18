# Phase 8 QA · AgriConnect 2.0

**19 December 2026 · Local regression passed.** Baseline `9279bb1` on `v2`. No public deployment. See [release assessment](PRODUCTION_READINESS.md), [walkthrough](DEMO_GUIDE.md) and [progress](PHASE8_PROGRESS.md). Verify hosted results for the exact tip under [v2 Actions](https://github.com/LeoriZZ/AgriConnect/actions/workflows/v2-ci.yml?query=branch%3Av2).

## What changed

- Account links expire after 30 minutes, rotate and are consumed transactionally. The verified email gate, administrator TOTP requirement and generic registration response apply to production. Development supports immediate sign-in and private file mail. Reset revokes sessions. MFA proof and recovery codes resist replay.
- The browser reads ten orders or twelve saved products per page. Seller searches and date filters run against all matching seller portions. Public farms return at most sixteen galleries per page. Smaller filter metadata and saved IDs are still whole collections.
- Delivery timestamps drive monthly and daily sales. Undated historical deliveries remain in lifetime totals. A shared projection reads public cards with reviews and images without per-card HTTP calls or per-item entity loading. Complex searches still use specifications. This review does not establish constant query counts across all routes.
- Upload processing admits two decoders per JVM. Ownership locks serialize quota reservations including pending rows. Defaults are 200 files and 100 MiB per grower. Existing preview and cleanup remove up to five unreferenced uploads older than 24 hours per confirmed request. Gallery and pending-object checks still protect private media.
- V7 and V8 add three tables and four new read indexes without modifying earlier migrations. Lab OpenAPI counted **92** operations. The SPA uses 86 by source inspection. PostgreSQL reported **26** application tables, eight successful migrations, zero unvalidated constraints, zero negative inventory and no unresolved uploaded gallery keys. The persistent lab retained 36 products.
- Added request correlation, private diagnostics, TLS containers, backup integrity and failure monitoring. The [hosted drill](https://github.com/LeoriZZ/AgriConnect/actions/runs/50376565994) passed after a GitHub checkout connectivity failure. It built both images and checked private HTTPS, an empty production catalogue, readiness, restoration into a new database, collision handling, corruption and backup failure reporting. Docker and native backup tools were unavailable on the Windows workstation.

## Automated results

| Suite | Phase 7 | Phase 8 | Result |
| --- | ---: | ---: | --- |
| Java 21, Spring and real PostgreSQL | 63 | 74 | Passed |
| Node frontend tests | 31 | 33 | Passed |
| Playwright Edge, including restart | 14 | 15 | Passed |
| **Total** | **108** | **122** | **Zero failures or skips** |

These are distinct tests. Browser assertions, repeated runs, scans and the container job are excluded from the count. Existing tests were retained. Java covered unknown accounts, link rotation, password proof, expiry, reset replay, session revocation, RFC vectors, recovery code reuse, private diagnostics, production login gates, quota enforcement, pagination, order visibility and dated sales. Concurrent tests covered last-stock checkout, simultaneous farmer withdrawal and checkout, and final coupon redemption. Transaction rollback and restart persistence passed.

[Frontend tests](frontend/tests/deliveries.test.mjs) check period boundaries and exclusion of open and cancelled revenue. [Recovery journey](frontend/e2e/security.spec.mjs) checks keyboard access, the local mailbox, URL scrubbing, password reset, sign-in and empty wishlist. The initial browser run uncovered an expired-session redirect that copied a confirmation fragment to the return route. Fixed it, reran the focused journey and then passed the complete suite. Updated captures wait for the prior account toast to disappear.

Maven package, Oxlint with warnings denied, TypeScript, Node tests and Vite production build passed. npm audit reported zero vulnerabilities. The OSV batch returned 111 results for 111 runtime Maven coordinates and no reported matches. These are point-in-time checks. They exclude the OS, base images and unreported vulnerabilities. History and candidate scans covered secret patterns, high-entropy strings, local credential matches, sensitive paths and binaries. Inspected workflow, generated test inputs and password field references. No credential values were selected for Git.

## Performance

[Benchmark](frontend/benchmark.mjs) ran the baseline and updated JAR on the same machine in separate synthetic lab schemas. Each held 1,476 listings across the six seeded growers. Six clients warmed up with 72 requests, then completed 480 GETs equally distributed across four routes. Latencies include reading and parsing JSON. The new sample served **267.52 successful requests/s** versus **179.92** before, about **49% higher**, with 0/480 errors in each run. Single runs do not establish production capacity.

| Route | Before median / p95 ms | After median / p95 ms |
| --- | ---: | ---: |
| Available products, 24 | 38.06 / 49.16 | 21.84 / 41.05 |
| Available products, 4 | 35.92 / 51.63 | 20.79 / 39.48 |
| Directory, first page | 27.71 / 45.03 | 20.22 / 44.86 |
| December harvest | 24.00 / 35.06 | 14.84 / 33.62 |

Directory tail latency changed little. The workload did not stress many distinct farms, long order histories or continuous writes. The default Hikari maximum remains ten with a three-second acquisition timeout. The lab SQL probes used `products_newest`, `image_owner_age` and `published_reviews`. The last two matched no rows, so those plans alone do not demonstrate scaling.

[Production preview](frontend/measure.mjs) ran on loopback with Edge 159 and the lab API. Desktop numbers are medians of five fresh-context loads after one warm-up. Mobile has one sample per page. Timings are unthrottled observations. LCP and first contentful paint are in milliseconds.

| View | Width | LCP before → after | FCP before → after | After CLS |
| --- | ---: | ---: | ---: | ---: |
| Home | 1440 | 328 → 416 | 328 → 384 | 0.0009 |
| Marketplace | 1440 | 476 → 608 | 216 → 240 | 0.0118 |
| Calendar | 1440 | 320 → 344 | 216 → 232 | 0.0030 |
| Home | 390 | 304 → 408 | 304 → 408 | 0.0009 |
| Marketplace | 390 | 428 → 460 | 208 → 224 | 0.0009 |
| Calendar | 390 | 336 → 316 | 228 → 208 | 0.0015 |

**Browser paint was slower in five of six samples.** Each view made 20 resource requests. Encoded resource bytes rose by 490 on home and 905 on shop and calendar. Profile with network and device throttling before setting public performance targets. These are local measurements without a Lighthouse or field score.

## Browser and accessibility

The read-only live lab walk followed 27 unique home, header and footer destinations. It rechecked home, shop, seasons and discovery at all five widths and recorded zero errors. Edge role journeys covered customer, farmer and administrator workflows including checkout, status updates, reviews, moderation, notifications, discounts, bulk requests and cleanup. The existing 21 axe checks and six new recovery checks reported zero violations under the selected WCAG tags. Browser checks used 390, 768, 1024, 1440 and 1920 px. Firefox 162 and WebKit 27.2 each passed 25 combinations across home, marketplace, calendar, forgotten password and sign-in, with no recorded HTTP, console, page or overflow failures. They did not run every signed-in flow. Automated checks do not establish full accessibility compliance.

## Gallery

Captured and reviewed desktop and mobile pairs. All marketplace activity shown belongs to fictional fixtures. No external delivery, payments or private production data were used.

| Screen | 1440 px | 390 px |
| --- | --- | --- |
| Home | [Desktop](docs/phase8/home-1440.jpg) | [Mobile](docs/phase8/home-390.jpg) |
| Marketplace | [Desktop](docs/phase8/shop-1440.jpg) | [Mobile](docs/phase8/shop-390.jpg) |
| Seasonal calendar | [Desktop](docs/phase8/season-1440.jpg) | [Mobile](docs/phase8/season-390.jpg) |
| Discovery | [Desktop](docs/phase8/discovery-1440.jpg) | [Mobile](docs/phase8/discovery-390.jpg) |
| Product details | [Desktop](docs/phase8/detail-1440.jpg) | [Mobile](docs/phase8/detail-390.jpg) |
| Customer dashboard | [Desktop](docs/phase8/account-1440.jpg) | [Mobile](docs/phase8/account-390.jpg) |
| Coupon checkout | [Desktop](docs/phase8/coupon-1440.jpg) | [Mobile](docs/phase8/coupon-390.jpg) |
| Farmer analytics | [Desktop](docs/phase8/sales-1440.jpg) | [Mobile](docs/phase8/sales-390.jpg) |
| Administrator dashboard | [Desktop](docs/phase8/admin-1440.jpg) | [Mobile](docs/phase8/admin-390.jpg) |
| Forgot password | [Desktop](docs/phase8/forgot-1440.jpg) | [Mobile](docs/phase8/forgot-390.jpg) |
| Verify email | [Desktop](docs/phase8/verify-1440.jpg) | [Mobile](docs/phase8/verify-390.jpg) |
| Password reset | [Desktop](docs/phase8/reset-1440.jpg) | [Mobile](docs/phase8/reset-390.jpg) |

## Reproduce

Start the [lab](README.md#writable-local-marketplace) on the prepared Windows host. Follow [Verify](README.md#verify) to package Java and run the complete regression. With JDK 21 on PATH, the production browser build and the lab available, run the following sequentially in `frontend`. The isolated load and browser suites share ports 5176 and 8183.

~~~powershell
npm.cmd run lint
npm.cmd run typecheck
npm.cmd test
npm.cmd run build
npm.cmd audit --audit-level=high
npm.cmd run e2e
node lab.mjs --load
node measure.mjs after
node measure.mjs after firefox
node measure.mjs after webkit
~~~

Keep the host’s actual mail credentials and Cloudinary account out of tests. External provider delivery, cloud deletion, disaster recovery at scale, physical-device checks and public release remain [separate gates](PRODUCTION_READINESS.md).
