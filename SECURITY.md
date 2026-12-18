# AgriConnect security model

AgriConnect 2.0 is intended for local development and security testing. Real customer data and production hosting require a separate deployment review.

## Identity and credentials

- Public registration accepts CUSTOMER and FARMER. Email is trimmed and lowercased with Locale.ROOT. PostgreSQL enforces uniqueness through the lower(email) index. Profiles and their accounts are created atomically.
- Use 15–128 characters and a password manager. Spaces are preserved. Confirmation must match. Password fields are write-only, request records redact their string representation, and response DTOs exclude hashes. Do not enable request-body logging or put passwords in URLs, command arguments, documentation, Vite variables or source control.
- Spring Security Pbkdf2PasswordEncoder uses a new 16-byte random salt and 600,000 PBKDF2-HMAC-SHA256 iterations. The JDK supplies this algorithm. The work factor follows the [OWASP password storage guidance](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html#pbkdf2). Plan versioned hashes and benchmark changes before altering encoder settings.
- Failed logins use a generic message. Unknown accounts still incur a dummy hash check. A bounded, process-local fixed window permits six outstanding or failed attempts per normalized email and 60 per remote IP per 15-minute window. A successful login clears the email counter and removes its own IP reservation. Further attempts return 429. The same checks cover current-password verification. Registration separately reserves up to 30 structurally valid submissions per remote IP per 15-minute window before hashing. Further submissions return 429. Loopback development keeps the original 201 and 409 responses. Production returns the same empty 202 for a new or duplicate registration after hashing.

## Verification, recovery and second factors

Production requires verified email for all roles, including accounts created before V7. Use **Verify email** to request a link. Development permits immediate login for local demonstrations and regression compatibility. The loopback provider writes private letters to `.local/agri_lab/mail` in the lab or `.local/mail` in ordinary dev. Protect this folder with OS permissions and remove expired letters privately. No browser endpoint lists mail.

[AccountLinks](backend/src/main/java/in/agriconnect/market/AccountLinks.java) creates 256-bit random URL-safe secrets. The database stores SHA-256 digests and a 30-minute deadline. A replacement invalidates the previous link for the same purpose. Verification also requires the registration password. Reset proves mailbox control, verifies the address, clears pending links, increments the session version and preserves admin MFA. A locked user row plus a conditional delete prevent competing consumers from using the same proof. Form links use URL fragments and the UI replaces the fragment before submission. No analytics scripts run on these pages.

Requests for unknown, disabled and eligible accounts receive the same 202. Delivery runs after commit with a bounded in-process production queue. Configure authenticated SMTP with mandatory STARTTLS, certificate validation and a trusted sender. Links use the first configured origin. Monitor mail queue and delivery failure events. A process crash can lose queued mail. Request a fresh link. Account-link traffic shares a 30-request peer budget per 15 minutes, with four attempts per purpose and normalized address or token digest. This reduces abuse without promising constant response times. See [OWASP recovery guidance](https://cheatsheetseries.owasp.org/cheatsheets/Forgot_Password_Cheat_Sheet.html).

[AdminFactors](backend/src/main/java/in/agriconnect/market/AdminFactors.java) implements [RFC 6238](https://www.rfc-editor.org/rfc/rfc6238) with six digits, SHA-1 HMAC and 30-second steps. It accepts an adjacent step for clock skew and rejects previously used or older steps. A locked row serializes challenges. The 160-bit seed uses AES-GCM with a fresh nonce and the account ID as associated data. Store the random 32-byte Base64 `MFA_KEY` separately from PostgreSQL. Back it up securely. Losing it prevents normal TOTP login. The eight random 128-bit recovery codes are shown once and stored only as digests. A successful use deletes one. Password-only admin login is disabled in production. Dev enforces MFA after console enrollment.

Use a private, unrecorded interactive console. Enter the setup key in a trusted authenticator and prove a current code. Store the recovery codes offline, clear scrollback, request email verification and wait for the next step. For an existing administrator without a factor use `--enroll-admin` and the account password. There is no self-service removal or replacement endpoint. If locked out, use a backup code and have a second authorized operator arrange a reviewed recovery. Never put the MFA key or setup output into a ticket, screen recording or log.

## Browser session

1. The browser requests GET /api/v1/auth/csrf with credentials included. Spring creates an anonymous session and returns a masked token. Keep the cookie and send the token as X-CSRF-TOKEN for POST, PUT and DELETE, including signup, login and logout. Follow [Spring Security CSRF guidance](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).
2. On successful password verification, AuthController invalidates the pre-login session and explicitly saves a fresh SecurityContext in HttpSessionSecurityContextRepository. Only ID, role and account version are in the principal. The session ID and CSRF token rotate. See [Spring Security session persistence](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html).
3. AGRISESSION is an HttpOnly host-only session cookie with SameSite=Lax and path /. Production uses Secure and requires HTTPS. Local HTTP is limited to the dev profile bound to 127.0.0.1. Session IDs are excluded from URLs. Sessions expire after 30 minutes of inactivity. POST /auth/logout clears the session and cookie. A password change verifies the existing password, increments auth_version and invalidates the current session.
4. SessionCheck rechecks enabled, demo flag, credential presence, role and auth_version against PostgreSQL before authorization. Suspension and reactivation each increment the version. Stale sessions are rejected even after reactivation. Already executing requests are not forcibly interrupted.
5. The React context restores the account through GET /auth/session after refresh. No credentials, bearer tokens or account snapshots are persisted in browser storage. Sessions are local to the running Java process. A restart requires a fresh login and preserves account and marketplace data.

## Origins and deployment

The preferred production topology serves the browser and /api on the same HTTPS origin. The Vite client normally uses the page hostname and port 8080 in development. The lab launcher pairs UI port 5175 with API port 8182 and allows only the matching loopback origin. Use 127.0.0.1 consistently across the app and Swagger to share a session. Only exact configured HTTP(S) origins receive credentialed cross-origin responses. The default development list includes port 5173 on localhost and 127.0.0.1. Production requires a configured HTTPS mail origin and rejects HTTP origins, enabled Swagger, local schema selectors, LAB_ADMIN, and insecure session cookie settings. [Production database rules](DEPLOYMENT.md) restrict remote connections to verified TLS. SameSite=Lax limits cross-site cookies, even with CORS configured. Keep database settings in server-side environment variables.

## Authorization

| Identity | Allowed actions |
| --- | --- |
| Visitor | Public catalog, visible product images and reviews, approved storefronts, readiness, CSRF, registration, login and optional session lookup |
| Customer | Own profile, password, addresses, cart, wishlist, checkout, history, eligible cancellations and reviews of delivered purchases |
| Farmer | Own profile, password, storefront, drafts, photo uploads, galleries, inventory, order portions and revenue. Public sales require approval. |
| Administrator | Own profile and password, paged account search, account suspension/reactivation for non-admins, farmer verification, product and review moderation, and metrics |

Spring Security checks the role at the HTTP boundary. CurrentActor obtains the principal from the security context. Service and repository lookups constrain ownership. A client cannot choose a buyer or seller ID for private marketplace operations. Unknown or unowned objects generally return 404. Controllers use DTOs. Public farm responses omit email, phone, exact location, review reason and private identity details.

Storefront edits resubmit a farm for review. Pending or rejected farms cannot publish. Public searches, product reads, cart additions and checkout require an enabled, approved seller and a published, unmoderated, unarchived listing. A farmer can still fulfil historical orders. No Aadhaar or identity document is requested. Use only public-safe text in storefront description and specialty fields.

## Administrator setup

Run the following once in an interactive Windows terminal from this checkout, with the API stopped so Windows can replace the JAR.

~~~powershell
Set-Location D:\javam
.\start-api.cmd admin
~~~

Use a new email address. Enter and confirm a unique password when prompted. Java reads it without echo. The command launches on an ephemeral loopback port, creates the administrator and PROVISION audit event transactionally, prompts for authenticator enrollment, then exits. If enrollment is interrupted, finish with `--enroll-admin` against the same profile and database. Existing emails cannot be promoted. Start the normal server with `.\start-api.cmd`. There is no default administrator and no HTTP mechanism for assigning roles. Limit access to this workstation, database and CLI to trusted operators.

Verification, suspension, reactivation, listing moderation and review moderation require a reason. Each successful action and its audit entry commit together. Audit records contain actor ID, action, target type and ID, reason and timestamp. Keep private information out of reasons. The audit table has no public API and is not a tamper-proof external log.

## Demo and tests

The old X-Demo-Actor header has no authentication effect. The optional demo command loads fictional data in agri_demo. Demo users have no password and cannot sign in. Registration and admin provisioning are disabled in demo mode. Production refuses demo flags, mixed development profiles and insecure cookie settings. Swagger and OpenAPI JSON require explicit loopback development. Tests and the opt-in writable lab use randomly generated local credentials.

### Writable local lab

The launcher requires the dev profile, loopback host, local PostgreSQL, explicit AGRI_LAB and a dedicated agri_lab or random it_lab_ schema. Startup refuses a populated unmarked lab. Credentials in the ignored local JSON file are plaintext initial sign-ins for fictional accounts. Protect its directory using the workstation account's file permissions. Never share this file or add it to Git. Server authentication always uses the normal password encoder, session checks, CSRF and role rules. The lab cookie is separate from the public application.

### Uploads and feedback

- Only farmers can upload. Java checks the actual decoder format and dimensions before rendering a fresh JPEG. The upload limit is 5 MiB, 16 million pixels and 8000 pixels per side. Stored images have a maximum long edge of 1600 pixels. Uploaded names never become paths. Listing writes check ownership of every upload key. The media endpoint accepts a UUID and serves JPEG only for its owner, an eligible public listing or a moderated listing under administrator review.
- Removing a photo detaches it when saving a listing. Farmers may preview and explicitly delete batches of their own unattached images older than 24 hours. Pending writes remain inaccessible. Gallery transactions lock the upload row and cleanup checks all references, including drafts and archives. Save open edits first. Cleanup can be retried after an interruption. Add quotas and review retention before public release. The optional Cloudinary adapter uses server-side Basic authentication over HTTPS and unlisted public delivery URLs. A known CDN URL can bypass local visibility changes. Use private delivery and revocation before hosting restricted photos.
- Only the purchasing customer may write a review after delivery. A unique constraint prevents duplicates. Role checks, customer-scoped updates and the delivered-line query prevent seller self-review and cross-account edits. Reviews expose no private account fields. Administrators can hide and restore reviews with an audited reason.

## Agricultural features

Public season and comparison reads exclude drafts and hidden offers. Only administrators may change the calendar. A grower can supply a public name independently of their account name. The backend validates coordinate pairs and rounds to tenths of a degree before storage. Use a nearby town, never a residential point. Leave both blank to withdraw sharing. Private location, buyer addresses and contact details stay out of discovery. The shopper’s reference point remains in browser memory.

Customers own their saved farms and bulk requests. Only the product owner can quote or withdraw. Customer decisions and farmer responses lock the corresponding request and validate its state. Keep personal data out of requirements and quote notes. Alerts use the authenticated recipient for reads and changes. A foreign notice ID returns 404. Writes use the existing session and CSRF checks.

Promotion scope comes from the authenticated role. Farmers control only their own campaigns, administrators control marketplace campaigns. Prices, discounts and quota consumption are server decisions. A preview consumes no stock or usage. A committed order consumes one use, including after cancellation. Replays cannot duplicate the order or its alerts.

## Limitations before release

This is a single-instance design. Session and throttling state disappear on restart. Multiple replicas would need shared state or a revised routing and revocation design. Add distributed abuse controls at the edge and monitored audit retention. Test real SMTP, key custody and emergency recovery with an operator. Review TLS, trusted proxy IP handling, browser security headers, database permissions, backups, load limits and dependency updates. Test the deployed configuration separately. The included suite covers application behavior. Production assurance requires additional testing.

## Operating controls

Use only exact trusted HTTPS origins. Behind a reverse proxy the application sees the peer IP. Do not use arbitrary forwarded headers for rate limits. A single proxy can cause unrelated users to share one quota. Review trusted proxy configuration and implement edge limits before inviting public accounts.

Do not serve the checkout directory, Git repository, backend working directory or lab web server. Serve only the production build. Configure a dedicated, private, non-symlink directory for disk images with no other writers. Unknown storage providers fail startup. Never point test processes at production storage. The integration fixture overrides storage and directory in addition to using isolated database schemas.

[Phase 7 evidence](PHASE7_QA.md) covers registration throttling, guard failures, protected images and retries. Recheck dependency advisories before release and after upgrades. Keep database logs and ECS output access-controlled. Suppress bodies, sensitive query strings, exception SQL details and authentication headers at the collector and edge.
