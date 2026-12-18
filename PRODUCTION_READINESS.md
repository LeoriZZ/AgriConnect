# AgriConnect 2.0 release assessment

**Suitable for a local demonstration and private staging rehearsal. Public release remains gated.** See [QA](PHASE8_QA.md), [security](SECURITY.md), [deployment](DEPLOYMENT.md) and [restore](BACKUP_RESTORE.md). The original 1.0 deployment remains separate.

| Area | Verified evidence | Before accepting real accounts |
| --- | --- | --- |
| Authentication | Local email verification and reset, session revocation, encrypted TOTP seeds, recovery code consumption and production guards | Test the actual SMTP relay, authenticated sender domain, bounces, resend behavior, safe console provisioning and emergency MFA recovery. Arrange encrypted key escrow. |
| Access and abuse | Role and ownership tests, CSRF, cookie flags, generic production signup, private operations, bounded throttles | Configure trusted proxy and per-client edge limits. The API currently sees proxy peers. Process-local throttles and sessions reset on restart. No horizontal failover. |
| Media | Normalization, bounded decode concurrency, quotas, owner checks and retryable cleanup | Local disk remains the default. No live Cloudinary credentials were available. Require private delivery and test upload, retrieval, deletion and failure recovery before enabling external storage. Schedule orphan reviews and disk alerts. |
| Data and operations | Eight migrations, PostgreSQL concurrency and rollback, server pages and a hosted container restore exercise | Rehearse a timed off-site database and photo recovery with real key management, monitor jobs, confirm retention policy and set service targets. |
| Performance and accessibility | Synthetic comparison, 27 axe scans and three browser engines | Profile slower devices and networks, investigate the higher observed desktop LCP, and test with screen readers. Run sustained write-heavy and many-farm loads. |
| Delivery | Separate Dockerfiles, Caddy HTTPS, persistent volumes and readiness checks | Approve a separate target and budget. Pin and scan image digests, test real DNS, certificates and firewall rules. Publish contact, privacy and data-removal policies. Verify asset rights. |

## Hosting estimates

- For assessment, keep the existing workstation and loopback lab. There is no additional hosting subscription. The site depends on the workstation staying on.
- For a small approved pilot, consider a managed Java service and PostgreSQL with a same-origin gateway and private durable storage. [Render’s July 2026 example](https://render.com/articles/how-much-does-cloud-application-hosting-cost-for-small-businesses) estimates **US$13/month** for an entry web service and database before extras. This is a historical estimate, not a quote or sizing recommendation. Check [current prices](https://render.com/pricing), memory for Java and image processing, region, disk, backups, egress, monitoring, mail, tax and domain costs before deciding.
- A private VM can run the supplied Compose setup with more operator responsibility. Size and price it from measured peak memory, storage and backup needs. Use a separate v2 project, database and secrets in either arrangement.

No hosting resources, mail service, public endpoint or real payment integration were provisioned.
