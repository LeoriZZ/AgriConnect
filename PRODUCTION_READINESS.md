# AgriConnect 2.0 · production readiness

**Decision — ready for a separately authorized staging exercise. Public traffic remains on hold.** No service was provisioned, no billing was enabled and the original Vercel target remains independent. See [local verification](PHASE7_QA.md) and [release runbook](DEPLOYMENT.md).

| Area | Evidence in Phase 7 | Release gate |
| --- | --- | --- |
| Application | Java 21 JAR, Vite build and isolated PostgreSQL suites. Branch CI has read-only repository permissions. | Verify the hosted run, use reviewed immutable artifacts, recheck dependencies and approve a separate v2 target. |
| Sessions | Secure, HttpOnly, SameSite=Lax cookies in prod, CSRF, exact origins and account version checks. | Test HTTPS and cookie rotation through the chosen proxy. Configure trusted client IP handling, edge rate limits and session capacity. Use one replica until sessions and throttles are shared. |
| Identity | Registration and login have separate bounded quotas. Lab credentials are generated locally. Production rejects lab/demo modes. | Add email verification, recovery, administrator MFA, abuse controls and an account incident procedure before real-user onboarding. |
| Database | V1–V6 on PostgreSQL 17. Hibernate validates mappings. Remote production URLs require verified TLS. Health checks read the catalog. | Verify CA and role permissions on staging, size the pool, validate backups and rehearse recovery. |
| Images | Local uploads, access rules and manual cleanup tested. Cloud adapter verified with simulated HTTP. | Use a private durable volume or approve a separate storage account. Verify capacity, retention, access revocation, CDN invalidation and real upload/read/delete before cloud use. |
| User experience | Responsive tests, axe scans, keyboard tests and production resource measurements. | Test physical devices, screen readers, slower networks and realistic catalog volumes. Confirm image and user-content rights and publish retention, privacy and contact policies. |
| Observability | Production emits [ECS JSON](https://docs.spring.io/spring-boot/reference/features/logging.html). Handlers return limited problem details. | Route logs to a restricted destination. Alert on readiness failures, 5xx, throttles, database saturation, image errors, low disk and missed backups. Establish owners and escalation times. |

## Candidate hosting options

1. **Small single-host installation.** Use a separate Linux VM with an HTTPS reverse proxy serving the Vite files and forwarding the API to one loopback JVM. A locally bound PostgreSQL server and private image volume keep operations simple at a small scale. Budget separately for encrypted off-host snapshots. This option places updates, downtime, database maintenance and restoration on the operator.
2. **Managed alternative.** [Render's hosting comparison](https://render.com/articles/how-much-does-cloud-application-hosting-cost-for-small-businesses) illustrates a roughly US$13/month starting combination for an always-on web service and small managed PostgreSQL instance before extras. Treat this as an example only. Recheck [current pricing](https://render.com/pricing), region, private networking, memory for image decoding, storage and backup limits. A static site can serve the React output behind the same public gateway. An expiring free database is unsuitable for durable records.
3. **Image storage.** Compare a mounted persistent volume with the [Cloudinary free plan](https://cloudinary.com/pricing) for public-safe artwork. The current cloud adapter uses public delivery. Private seller photos require a private delivery design and a revocation test. Never use an ephemeral container filesystem for persistent photos.

Review actual quotes and hosting terms with the owner before provisioning. Avoid cross-site session dependencies by keeping the SPA and API behind a common HTTPS host. Use a private service endpoint or firewall the JVM so the edge cannot be bypassed.

## Operational limits

- Spring sessions and quotas reset on restart. Upstream IP aggregation can throttle multiple people together. The app has no distributed cache, email delivery or automatic account recovery.
- Directory filters still traverse paged results. Order histories, wishlists and reporting need size limits before significant growth. Benchmark with representative data and simultaneous users. The current timings describe a small local lab.
- Manual cleanup is restricted to batches of five per farmer. Check for interrupted pending uploads and storage capacity. Back up PostgreSQL and bytes together. Pending objects remain quarantined until retried.
- No payments, physical delivery service or external price feeds. Accepted quotes record agreements. All screenshots show local fictional activity.
- Consider host log alerts first. A later error tracker or OpenTelemetry collector needs consent, redaction tests and cost review. Disable request-body, cookie and authorization capture. Avoid email addresses, user names and order contents in error metadata. No monitoring account was created.
