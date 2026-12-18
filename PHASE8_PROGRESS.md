# Phase 8 checkpoints

## 19 December 2026 · resumed from 9279bb1

- Verified GitHub and local v2 at the Phase 7 tip. Main remains 5750112. No staged changes at resume.
- Implemented V7 and V8, recovery mail, password reset, MFA, server pages, delivery aggregates, public read projections, image quotas and request diagnostics.
- Prior local checks passed 72 Java and 33 Node tests, type checking, lint and production bundling. Six-client synthetic benchmark improved from 179.92 to 267.52 successful requests/s, zero failures in each 480-request run.
- The first browser pass stopped after 13 successes. A stale session interrupted the new verification page. Rechecking the recovery fix and stricter production mail configuration.
- Pending work includes container and restoration tests, final regression, screenshot inspection, documentation and verified v2 pushes. No public deployment or Phase 9.

## Recovery milestone

The isolated Playwright recovery test now passes, including keyboard navigation, six axe scans and checks at five widths. An expired cart request no longer copies a mail token into a return URL. Added production-only tests for unverified users, generic duplicate signup and administrators without MFA. Refreshing the complete suites before the first milestone push.

## Backend milestone

The full Java package run passed 73 tests with no errors or skips. Production guards, account and token lifecycle, MFA, private operations, ownership, pagination and media quotas passed. Node passed 33 tests, lint, type checking and build. The workload and lab launcher use isolated schemas and generated local secrets. Final browser regression is running. Bash syntax and local YAML parsing passed for the upcoming operations milestone.

## Operations milestone

Backed up the backend as `16fc5ce` and verified GitHub refs. The running lab has eight applied migrations, 26 application tables, 92 API operations and 36 visible products. Local read-only checks found no negative inventory, unresolved gallery uploads or unvalidated constraints.

Reviewed the production build contexts, an isolated HTTPS Compose stack and the database backup, integrity, freshness and fresh-target restore scripts. The six Bash files pass syntax checks and SnakeYAML parsed both manifests. This Windows host lacks Docker and pg_dump. The v2 workflow now runs the container and recovery drill on an isolated Linux runner with transient credentials and no public deployment.

## Browser milestone

Pushed operations at `a77e847`. The hosted runner lost connectivity during checkout and the failed jobs were retried. Local Edge passed 14 journeys plus one restart, including all original tests. The page checks exercised 390, 768, 1024, 1440 and 1920 px. The 21 existing axe checks and six additional recovery checks reported no violations. The account-created toast is allowed to finish before gallery capture. Remaining work covers cross-engine results, the gallery, final release documents and hosted confirmation.

## Cross-browser and container checks

The backend CI passed. The [operations retry](https://github.com/LeoriZZ/AgriConnect/actions/runs/50376565994) passed the private HTTPS container and PostgreSQL restore job. Firefox 162 and WebKit 27.2 each passed five public routes at five widths. Reviewed 24 screenshots from the lab and isolated fixtures, including checkout, all workspaces and empty recovery forms. Adding a concurrent grower stock withdrawal versus checkout test to complement competing buyers and final-coupon tests.

## Final local checkpoint

The frontend milestone `a80c876` is on GitHub. All 74 backend tests passed including the added stock race. Together with 33 frontend tests and 15 Playwright tests the local total is 122. Both jobs for the operations milestone passed. The [QA report](PHASE8_QA.md) records slower browser paint, faster synthetic throughput, 24 screenshots, test scope and outstanding provider gates. Final synchronization requires a clean index, a secret scan, matching refs and successful regression and rehearsal jobs against the final commit. See [v2 workflow results](https://github.com/LeoriZZ/AgriConnect/actions/workflows/v2-ci.yml?query=branch%3Av2).
