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
