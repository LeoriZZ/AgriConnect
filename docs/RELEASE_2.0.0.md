# AgriConnect 2.0

AgriConnect is a farm-to-household marketplace for Karnataka with a Java 21 API, React storefront and PostgreSQL database. The writable local demo starts with 36 fictional listings and private credentials for the customer, farmer and administrator roles.

| Phases | Highlights |
| --- | --- |
| 1–2 | REST API, PostgreSQL persistence, Flyway, catalogue, inventory, cart and transactional multi-farmer checkout |
| 3–4 | Account sessions and authorization, storefront approvals, accessible browsing and role dashboards |
| 5–6 | Uploaded photos, verified purchase reviews, seasonal discovery, farm discovery, price comparison, quotations, promotions and notifications |
| 7–8 | Reliability and accessibility work, email verification and recovery, admin TOTP, scoped pagination, delivery-based analytics and private HTTPS and database recovery rehearsals |

The release includes 92 REST operations and eight Flyway migrations. The Phase 8 implementation passed **122 automated tests** with zero skips or failures: 74 Java and PostgreSQL, 33 frontend, and 15 Playwright. The hosted container rehearsal verified HTTPS, backup restoration and corruption detection. See the [QA report](https://github.com/LeoriZZ/AgriConnect/blob/v2/PHASE8_QA.md) for methods and evidence.

Start with the [Windows setup](https://github.com/LeoriZZ/AgriConnect/tree/v2#quick-start), [five-minute walkthrough](https://github.com/LeoriZZ/AgriConnect/blob/v2/DEMO_GUIDE.md) or [screenshot gallery](https://github.com/LeoriZZ/AgriConnect/blob/v2/docs/GALLERY.md).

The application demonstrates checkout and fulfilment locally. No payment or delivery service is connected. Live SMTP, optional Cloudinary validation and operational readiness checks remain prerequisites for public release. The [legacy Core Java mini-project](https://github.com/LeoriZZ/AgriConnect/tree/main) remains available on `main`.
