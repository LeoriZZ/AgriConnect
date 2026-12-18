# AgriConnect 2.0 · Phase 7 QA

**18 December 2026 · Local verification passed.** Starting point `b282fe6` on `v2`. No public release. [Production readiness](PRODUCTION_READINESS.md) and [deployment plan](DEPLOYMENT.md) record the remaining gates.

## Reproduce

On the prepared workstation open [the local marketplace](http://127.0.0.1:5175/). If stopped, run the following in PowerShell.

~~~powershell
Set-Location D:\javam
.\start-api.cmd lab
~~~

Use [private local sign-in instructions](README.md#writable-local-marketplace). Health returned UP, the UI and [Swagger](http://127.0.0.1:8182/swagger-ui/index.html) returned 200, and OpenAPI contained 81 operations. [Source coverage](FRONTEND_INTEGRATION.md) maps 79 to the frontend. The local lab retained its 36 listings, 23 crop groups and 11 seasonal windows. Synthetic orders and edits in the gallery belong to isolated tests.

## Regression results

| Check | Result | Scope |
| --- | --- | --- |
| Java 21, Spring Boot and real PostgreSQL 17 | 63 passed, zero failures, errors or skips | 53 existing plus 10 new tests |
| Frontend | 31 passed, zero failed or skipped | 29 existing and two comparison cases |
| Playwright in Edge | 14 passed, zero failures | 13 before restart and one after, including two new journeys |
| Total | **108 passed** | All 94 previous tests retained. Repeated runs counted once. |
| Build | Passed | Maven package, TypeScript, oxlint with warnings denied and Vite production build |
| Layout | 95 document overflow checks passed | 19 views at 390, 768, 1024, 1440 and 1920 CSS pixels |
| Automated accessibility | 21 axe scans, zero violations reported | 19 desktop and two mobile states. WCAG 2 A/AA, 2.1 A/AA and 2.2 AA tags |
| Additional browsers | 30 page and size checks passed | Playwright Firefox 162.0 and WebKit 27.2. Guest home, marketplace and calendar at all five widths |

Run `mvn -B -ntp "-Dtest=*Test,*IT" package` in `backend`. In `frontend` run `npm.cmd run lint`, `npm.cmd run typecheck`, `npm.cmd test`, `npm.cmd run build` and `npm.cmd run e2e`. See [test setup](README.md#automated-browser-tests). The lab and browser suite have separate ports, cookies, image directories and PostgreSQL schemas. Destructive tests use temporary schemas. The intentional late checkout failure generated a PostgreSQL warning. A Node terminal colour warning was unrelated to page execution.

## Functional and security findings

- **Accounts.** [AccountIT](backend/src/test/java/in/agriconnect/AccountIT.java) covers normalization, hashed passwords, privilege rejection, email throttling, session fixation, CSRF, logout, short-session expiry, changes to passwords and suspension. Registration previously had no separate limit. It now reserves 30 validated submissions per peer IP per 15 minutes. A changing forwarded header did not bypass the cap. Login still uses the existing email and IP limits.
- **Production.** [ProductionIT](backend/src/test/java/in/agriconnect/ProductionIT.java) observed secure cookie attributes, rejected a development origin and denied documentation reads. Guard tests cover local schema and credential variables, cookies and Swagger overrides. [Database checks](backend/src/test/java/in/agriconnect/config/ProductionDatabaseTest.java) reject insecure remote URLs before datasource startup. The production test emitted structured logs. Local development intentionally uses loopback HTTP. No public TLS endpoint was tested.
- **Input and privacy.** Reviewed DTO length, quantity, role and ownership checks, parameterized JDBC and Criteria searches and React text rendering. A markup-like search remained literal text. Reviewed the changed source for unsafe interpolation, HTML injection and credential persistence. No raw secrets were observed in sampled responses or application logs. Connection and schema metadata can appear in server logs. Keep those logs private. This was an application review, not a penetration test.
- **Customer, farmer and admin.** [Browser journeys](frontend/e2e/market.spec.mjs) exercised registration, login, address editing, comparison, favourites, cart, coupon, checkout, order history, cancellation, verified reviews, grower submission, approval, image upload, product editing, inventory, bulk quotes, promotions, fulfilment, account controls, moderation and calendar management. A blank coupon now shows a field-specific message. The lowest-price label requires available offers from more than one farm.
- **Transactions.** [Reliability tests](frontend/e2e/reliability.spec.mjs) covered cross-account denials, one remaining unit, duplicate replay, cancellation and late rollback. [AgricultureIT](backend/src/test/java/in/agriconnect/AgricultureIT.java) checks simultaneous coupon redemption, expiry, scope, caps, rollback and alerts. A fresh process recovered the order, upload, stock, rating, favourite, quotation, saving and read notifications.
- **Images.** Previously unknown providers silently fell back to disk and detached bytes accumulated. V6 adds a pending flag and two indexes without rewriting V1–V5. Cleanup requires farmer authorization and CSRF. Tests cover foreign access, archived references, recent uploads, pending keys, preview, cancel, removal of a real disposable JPEG and idempotent retry. [StorageTest](backend/src/test/java/in/agriconnect/market/StorageTest.java) covers exclusive disk writes, path validation, mock Cloudinary upload/read/destroy, missing acknowledgements and service failure. No live cloud credentials were available. Test live access, revocation and timeouts before adoption. See [Cloudinary API](https://cloudinary.com/documentation/image_upload_api_reference).
- **Dependencies.** npm audit reported zero known vulnerabilities after removing Motion and its unused transitive packages. Maven dependency:list resolved 106 runtime coordinates and the OSV batch lookup returned 106 results with no matching advisories. These checks are point-in-time evidence. No dependency upgrade was indicated by the results.
- **Browsers.** Reviewed screenshots before and after changes. The intermediate mobile calendar cropped the grower's face. The final crop preserves the face and produce. Tracing also identified the delayed local banner and footer as shift sources. A stable strip and minimum content height fixed the large jumps. Reviewed dialog Escape, focus return, keyboard skip navigation, reduced motion, labels, contrast, target sizing, responsive tables and the mobile wishlist shortcut. An earlier manual development session logged rejections originating in a browser extension. The isolated browser checks did not reproduce those errors. After resuming the lab, a clean Edge session reached 27 distinct homepage, header and footer destinations. Four public views passed 20 additional document-width checks across the five requested widths. That session recorded zero page errors, console errors, failed HTTP statuses or non-cancelled request failures.

## Performance evidence

Run `node measure.mjs after` in `frontend` after a production build with the lab running. Use `node measure.mjs after firefox` or `node measure.mjs after webkit` for the additional browser checks. [Measurement script](frontend/measure.mjs) uses a loopback Vite preview on 5177, the same lab API and fresh Edge 159 contexts. The same script ran on the baseline before edits. Desktop measurements use one warm-up and medians of five navigations. Mobile uses one sample per view. No CPU or network throttling. LCP and first contentful paint are milliseconds. The shift column sums layout entries without recent input during initial load. Bytes are summed encoded resource body sizes through network idle, excluding the document. Lazy loads can vary. This is a browser timing comparison without a Lighthouse score.

| View | LCP before → after | FCP before → after | Shift before → after | Bytes before → after |
| --- | ---: | ---: | ---: | ---: |
| Home 1440 | 316 → 312 | 316 → 312 | .0233 → .0009 | 2,536,200 → 1,857,836 |
| Home 390 | 312 → 276 | 312 → 276 | .0385 → .0073 | 2,536,200 → 1,353,992 |
| Shop 1440 | 444 → 432 | 212 → 212 | .3109 → .0118 | 1,091,480 → 1,054,944 |
| Shop 390 | 388 → 388 | 192 → 188 | .5345 → .0009 | 1,091,480 → 1,054,944 |
| Calendar 1440 | 340 → 296 | 200 → 192 | .3798 → .0030 | 1,170,673 → 781,131 |
| Calendar 390 | 352 → 324 | 200 → 208 | .7537 → .0015 | 1,170,673 → 781,131 |

- Entry JavaScript fell from 126.16 to 89.99 kB gzip. Workspace fell from 131.77 to 14.28 kB gzip with a separate 117.96 kB analytics chunk. The chart code is deferred, not eliminated. CSS now handles small transitions. The home response bodies for API calls fell from 28,667 to 17,090 bytes. Featured and seasonal reads request four rows. The bell reads counts only. The page component skips unchanged parent renders. Responsive WebP variants reuse the [project artwork](DESIGN_SYSTEM.md).
- The production frontend build took 1.07 s for the Vite step. Timing differences on loopback do not establish production speed. The mobile calendar's first paint moved 8 ms later.

### API timings and database

Five warm-ups and 20 sequential reads per endpoint using the same API paths. Values in milliseconds include HTTP and JSON parsing. Server startup history and machine load varied.

| Endpoint | Before median / p95 | After median / p95 |
| --- | ---: | ---: |
| Available products, 24 | 15.31 / 19.48 | 19.10 / 26.19 |
| Available products, 4 | 14.97 / 18.65 | 14.77 / 21.43 |
| Directory page 0 | 11.08 / 14.87 | 13.76 / 17.25 |
| December harvest | 8.43 / 10.56 | 12.76 / 16.13 |

**API tail latency increased in this sample.** Payload reduction is established. A general server latency improvement is not. Repeat under controlled load with more data before tuning capacity. Product page queries use entity graphs, gallery batches and stable ordering. The shared directory read occurred once on shop entry. Checkout avoided individual product-detail requests. Full order history, directory traversal and large comparisons remain scaling concerns.

Read-only PostgreSQL checks found 23 application tables, six successful migrations, zero unvalidated constraints, no negative stock and no unresolved uploaded gallery keys. Representative `EXPLAIN (ANALYZE, BUFFERS)` reads used `products_newest` for four eligible listing IDs (0.073 ms), `image_owner_age` for the cleanup selection (0.052 ms) and `published_reviews` for an aggregate (0.024 ms). The latter two had no matches. The gallery anti-join was not executed on that sample. These figures describe the individual SQL probes only. Hikari's maximum defaults to ten and is configurable.

## Gallery

All captures show local demonstration data. The before and after pairs use the same guest routes and viewport dimensions.

| View | Desktop before | Desktop after | Mobile before | Mobile after |
| --- | --- | --- | --- | --- |
| Homepage | [1440 px](docs/phase7/before-home-1440.jpg) | [1440 px](docs/phase7/after-home-1440.jpg) | [390 px](docs/phase7/before-home-390.jpg) | [390 px](docs/phase7/after-home-390.jpg) |
| Marketplace | [1440 px](docs/phase7/before-shop-1440.jpg) | [1440 px](docs/phase7/after-shop-1440.jpg) | [390 px](docs/phase7/before-shop-390.jpg) | [390 px](docs/phase7/after-shop-390.jpg) |
| Seasonal calendar | [1440 px](docs/phase7/before-season-1440.jpg) | [1440 px](docs/phase7/after-season-1440.jpg) | [390 px](docs/phase7/before-season-390.jpg) | [390 px](docs/phase7/after-season-390.jpg) |

| Final workflow | Desktop | Mobile |
| --- | --- | --- |
| Customer account | [1440 px](docs/phase7/account-1440.jpg) | [390 px](docs/phase7/account-390.jpg) |
| Product detail | [1440 px](docs/phase7/detail-1440.jpg) | [390 px](docs/phase7/detail-390.jpg) |
| Offer comparison | [1440 px](docs/phase7/comparison-1440.jpg) | [390 px](docs/phase7/comparison-390.jpg) |
| Checkout and coupon | [1440 px](docs/phase7/coupon-1440.jpg) | [390 px](docs/phase7/coupon-390.jpg) |
| Farmer analytics | [1440 px](docs/phase7/sales-1440.jpg) | [390 px](docs/phase7/sales-390.jpg) |
| Administration | [1440 px](docs/phase7/admin-1440.jpg) | [390 px](docs/phase7/admin-390.jpg) |

## Hosted Chromium follow-up

The [first GitHub Actions run](https://github.com/LeoriZZ/AgriConnect/actions/runs/50320198681) passed Java and frontend checks, then timed out looking for Next page after the customer cleared a category and sorted. URL changes can precede the React render. The sort handler now takes the latest filters from the URL. The browser journey checks the visible filter chip, its removal, restored pagination and the sorted next link before clicking. Five consecutive same-task filter-clear and price-sort checks passed in the local browser. The original navigation assertions, timeout and zero-retry setting remain in place.

During a local rerun under load, the photo was still processing when the 12-second DOM assertion expired. The test now waits for the actual upload response within the UI's 45-second upload budget, requires HTTP 200, then checks the rendered photo and its decoded dimensions. The image checks and application upload limits remain unchanged. The interrupted setup also left the dependent nearby-farm check without its fixture. A new isolated run passed all 14 browser tests including restart and all 21 axe checks. The repeat frontend run passed 31 tests, lint, type checking and build. The timings above are from the paired measurement run before these navigation and test changes. The follow-up build measured 89.99 kB gzip for entry, 14.29 kB for Workspace and 117.98 kB for Analytics.

## Repository review

The starting local and remote tips matched on v2. The scan covered the full v2 history, candidate paths and file contents, image metadata markers and matches against local credentials. Manual review resolved the workflow path, random test password variables and form attributes. No exposed credential was identified. The reviewed workflow runs tests only. Real environment files, temporary databases, generated credentials and local test runs remain excluded. Heuristic scanning does not guarantee the absence of every secret.

## Remaining release work

The viewport checks are emulation. No physical-device or manual screen-reader certification, hosted performance benchmark, live Cloudinary verification, production restore exercise or public deployment was performed. Additional engines covered guest routes only. The [release checklist](PRODUCTION_READINESS.md) includes proxy trust, identity recovery, MFA, retention, real storage, monitoring and backup validation. The [CI configuration](.github/workflows/v2-ci.yml) runs tests on a v2 push without deployment permissions. Hosted status must be checked against the pushed SHA.
