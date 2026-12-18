# AgriConnect 2.0

AgriConnect connects Karnataka farms with households. Customers can discover growers, compare harvests and order from several farms in one checkout. Farmers manage their storefront, listings, inventory and deliveries. Administrators review farms, accounts and public listings.

![AgriConnect marketplace](docs/phase8/home-1440.jpg)

[Five-minute demo](DEMO_GUIDE.md) · [Screenshot gallery](PHASE8_QA.md#gallery) · [Architecture](ARCHITECTURE.md) · [Database diagram](DATABASE_DESIGN.md) · [API](API_SPECIFICATION.md) · [Recovery](BACKUP_RESTORE.md)

The Phase 8 interface uses React, TypeScript and Vite. The Java 21 Spring Boot API manages sessions, authorization, inventory, totals and order transactions in PostgreSQL. The [frontend integration checklist](FRONTEND_INTEGRATION.md) maps each page to the API and lists remaining work.

See [Phase 8 QA](PHASE8_QA.md), [production readiness](PRODUCTION_READINESS.md) and the [deployment and recovery plan](DEPLOYMENT.md). CI on `v2` runs tests only. Production deployment remains a separate decision.

Earlier results include [Phase 7 QA](PHASE7_QA.md), [Phase 6 results and screenshots](PHASE6_QA.md), [Phase 5 tests](PHASE5_QA.md) and [Phase 4 gallery](PHASE4_QA.md).

**Local demonstration only.** Placing an order saves it and updates stock. AgriConnect does not collect payment or arrange physical delivery.

The v2 branch contains the new application. The original mini project is in [legacy](legacy/README.md) on this branch and at the root of main. The two applications both default to port 8080. Run one at a time.

## What to explore

- Buyers can search for growers, compare like-for-like produce, request quotes, use promotions, check out across farms and review delivered products.
- Farmers control harvest information, galleries, availability, sales, quotations and fulfilment. Administrators manage approvals, moderation, seasonal guidance and marketplace promotions.
- Spring Security protects role boundaries and sessions. Production requires verified email and administrator MFA. Development uses a private local mailbox. See [identity controls](SECURITY.md).
- Flyway manages eight PostgreSQL migrations. The Java services combine JPA with targeted SQL for stock locks, public product cards, paged history and delivery reports. See [Java OOP examples](DEMO_GUIDE.md#java-concepts-to-point-out).

## Writable local marketplace

On the prepared Windows machine use one PowerShell window.

```powershell
Set-Location D:\javam
.\start-api.cmd lab
```

Wait for the local marketplace message and open [AgriConnect](http://127.0.0.1:5175/). This starts PostgreSQL if needed, packages Spring Boot, starts it on 8182 and runs Vite on 5175. Stop both app processes with Ctrl+C. The portable database continues to run. On a fresh checkout follow the dependency and database steps below first, including `npm.cmd ci` in `frontend`.

Only the explicit `lab` mode initializes the writable `agri_lab` schema. It starts with 36 fictional listings, six approved farms, six categories, two buyers and an administrator. The banner marks this environment. No orders, ratings or revenue are seeded. Registration, approval, images, orders and reviews persist locally. Real credentials and personal information should stay out of this demo.

**Accounts.** Register a new customer or farmer, or read the generated sign-ins privately from `D:\javam\.local\agri_lab\credentials.json`. The starter accounts are `admin@demo.invalid`, `buyer-a@demo.invalid`, `buyer-b@demo.invalid` and `grower-a@demo.invalid` through `grower-f@demo.invalid`. Keep this ignored file private. It contains initial passwords only. Changing one does not update the file. A missing file for an existing lab stops startup to prevent a silent account reset.

**Try the complete flow.** Use separate browser profiles for the customer, seller and administrator. Submit a new storefront and add a draft with a photo. Approve it under Farmer reviews, publish the listing, then buy it from the customer profile. Advance the seller order through delivery. The buyer can then review the product, and the administrator can moderate that feedback. Moderated listings are recoverable under Moderation → Hidden listings.

## Agricultural features

- Open [In season](http://127.0.0.1:5175/#seasons) for typical Karnataka harvest windows. A calendar entry does not promise stock. The [reference notes](PHASE6_QA.md#seasonal-sources) describe the sources.
- Search [Our farmers](http://127.0.0.1:5175/#farmers) by public name, location, specialty and in-stock category. Nearby search requires a manually chosen reference point and a farm that has shared an approximate area. Follow a storefront to save it in your account.
- Find Yelakki Bananas in the lab. Under **Farm to door**, compare prices per kilogram or 500 g. Farmers edit crop, variety and harvest notes inside the listing editor.
- Request a bulk quote, then sign in as the listing’s grower in another profile. Respond under **Bulk requests**. Acceptance records an agreement only. No stock, order, payment or delivery is created.
- A grower can create a code for their produce. An administrator can create marketplace codes and maintain harvest months. Apply a code at checkout. Discounts and remaining uses are checked again when placing the order.
- In **Farmer → Products → Unused photos**, check for unreferenced uploads older than 24 hours. Save any open edits first. Confirmation permanently removes up to five eligible photos. Gallery images on saved drafts, hidden and archived products are protected.
- The bell opens your notifications. Refresh the list for recent activity.

## Windows quick start on the prepared workstation

The prepared workspace has its own JDK 21, PostgreSQL 17.12 cluster and generated development password. The backend launcher detects them and a cached Maven distribution. Open two PowerShell windows. If the servers are already running, go directly to [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) or [AgriConnect](http://127.0.0.1:5173/). Stop the API before rebuilding the executable JAR on Windows.

**API**

```powershell
Set-Location D:\javam
.\start-api.cmd
```

**UI**

```powershell
Set-Location D:\javam\frontend
npm.cmd run dev
```

Open [AgriConnect](http://127.0.0.1:5173/) after both processes start. The prepared setup uses loopback ports 5173 for Vite, 8080 for Spring and 55432 for the portable database. Use `127.0.0.1` consistently across the UI and API so session cookies work.

| Local mode | API command from `D:\javam` | What to expect |
| --- | --- | --- |
| Writable demo | `.\start-api.cmd lab` | The `agri_lab` schema combines the fictional catalog with authenticated shopping, selling and administration. The launcher includes the UI on port 5175. |
| Accounts and orders | `.\start-api.cmd` | The `public` schema starts with four categories. Products appear once approved farmers publish them. |
| Read-only catalog | `.\start-api.cmd demo` | The isolated `agri_demo` schema contains six categories, 36 products, six fictional farms and two fictional buyers. Registration and demo account login are disabled. |

Stop the API with Ctrl+C before switching modes, then refresh the website. Stop any separately launched frontend with Ctrl+C. The launcher selects the development profile. The JAR defaults to production when started directly. The portable database keeps its files under the ignored `.local` directory. Stop it separately from the project root.

```powershell
& .\.local\node_modules\@embedded-postgres\windows-x64\native\bin\pg_ctl.exe -D .local\pgdata -m fast -w stop
```

## Fresh checkout on Windows

Install JDK 21, Maven 3.9, Node.js 24 LTS or compatible newer Node, npm and Docker Desktop with Compose v2. Set JAVA_HOME to the JDK and put Maven and Node on PATH. This example uses a new checkout of the v2 files and an empty database. Use the existing checkout instructions above if .env already exists.

```powershell
Set-Location D:\javam
if (Test-Path .env) { throw 'Existing .env found. Keep your existing credentials.' }
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$password = [Convert]::ToBase64String($bytes)
(Get-Content .env.example) -replace '^POSTGRES_PASSWORD=$', "POSTGRES_PASSWORD=$password" | Set-Content .env -Encoding ascii
docker compose up -d --wait db
npm.cmd ci --prefix frontend
.\start-api.cmd
```

In the second window, run the UI commands above. Compose publishes PostgreSQL on loopback port 5433 by default. Use `docker compose stop db` to stop it while preserving the volume. A native PostgreSQL 17 installation works too. Create a dedicated empty database with a local role that owns its schema, then set POSTGRES_DB, POSTGRES_USER, POSTGRES_PASSWORD and POSTGRES_PORT in .env. Use plain KEY=value lines. Start the API from the backend directory when running manually so Spring resolves ../.env.

## Try a full order locally

1. In normal mode open [registration](http://127.0.0.1:5173/#register) and select Customer or Farmer. Use a unique email for each local test account, a full name and a password-manager-generated passphrase of 15–128 characters. Phone is optional. There are no shared passwords.
2. After automatic sign-in, reload to check session restoration. Use the account menu to sign out or switch to a separate browser profile for each role.
3. To create an administrator, stop the API with Ctrl+C if it is running in your terminal. In an interactive PowerShell window run `.\start-api.cmd admin` from the root. Enter a new email and use the hidden password prompts. The command exits after setup. Start the API again. If the server is already running elsewhere and the JAR has been built, use the direct command below to avoid rebuilding a locked JAR.
4. As a farmer, complete [Storefront](http://127.0.0.1:5173/#farmer/storefront) and submit it for review. As an administrator, open [Farmer reviews](http://127.0.0.1:5173/#admin/farmers), expand the application, review the details and record a decision with a reason.
5. As the approved farmer, use [Products](http://127.0.0.1:5173/#farmer/products) to publish a draft or add an in-stock listing. Choose an illustration from the local library if one matches the product.
6. As a customer, open the [marketplace](http://127.0.0.1:5173/#shop), choose a listing, add it to the cart and proceed to checkout. Save a test delivery address, review the quantities and total, then choose **Place demo order**. The Java server checks stock and calculates the final amount.
7. In [farmer orders](http://127.0.0.1:5173/#farmer/orders), advance the order through the allowed fulfilment stages. In [customer orders](http://127.0.0.1:5173/#account/orders), open the corresponding order and choose **Refresh status** to see each farm’s progress. Delivered items count toward the farmer’s [sales analytics](http://127.0.0.1:5173/#farmer/analytics).

Direct setup on the prepared machine with PostgreSQL already running

~~~powershell
Set-Location D:\javam\backend
& ..\.local\jdk21.0.13_1\bin\java.exe -jar target\agriconnect-2.0.0-SNAPSHOT.jar --spring.profiles.active=dev --setup-admin --server.port=0
~~~

The [security guide](SECURITY.md) describes sessions, throttling, verification and limitations. For manual development startup from `backend` with JDK 21 and Maven on PATH, set `$env:SPRING_PROFILES_ACTIVE='dev'` and run `mvn.cmd spring-boot:run`. [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) and [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs) are available in loopback development. Follow the [API reference](API_SPECIFICATION.md) for CSRF handling in Swagger. The browser app manages these headers automatically.

## Automated browser tests

Use the packaged JAR, running local PostgreSQL and installed frontend dependencies. Microsoft Edge is the default. Tests use fresh `it_lab_` schemas, ephemeral logins and ports 5176 and 8183. No orders are submitted to the regular database. The test runner restarts Spring before its final assertions. The JAR can be built using the lab command above.

```powershell
Set-Location D:\javam
$env:JAVA_HOME = (Resolve-Path .local\jdk21.0.13_1).Path
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
Set-Location frontend
npm.cmd run e2e
```

On a fresh setup use Java 21 on PATH in place of the workspace JDK. See [Phase 6 QA](PHASE6_QA.md) for coverage, constraints and screenshots.

## Verify

```powershell
Set-Location D:\javam
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
Invoke-RestMethod http://127.0.0.1:8080/api/v1/categories
Set-Location frontend
npm.cmd run lint
npm.cmd run typecheck
npm.cmd test
npm.cmd run build
Set-Location ..\backend
mvn.cmd "-Dtest=*Test,*IT" test
```

Expect `UP`, four categories in public or six in either demo mode, and a frontend build in `frontend/dist`. The frontend build includes TypeScript checking. The [browser checklist](FRONTEND_INTEGRATION.md#browser-checks) covers interactions that need a running application.

The explicit Maven command runs all backend unit and integration tests. A normal Maven package runs unit tests and creates the executable JAR. Integration tests require an available development PostgreSQL database with permission to create schemas. They use generated schemas, real HTTP ports and default dev origins. Each integration class removes its own schema after completion. An interrupted test JVM may leave an isolated `it_` schema. RestartIT restarts Spring and its pool against the same PostgreSQL server. The rollback test injects a constraint error into its own test schema. Never use production credentials for tests. If Maven is only cached here, use the following from the project root for integration testing.

```powershell
$env:JAVA_HOME = (Resolve-Path .local\jdk21.0.13_1).Path
$maven = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-3.9.16" -Recurse -Filter mvn.cmd | Select-Object -First 1
Set-Location backend
& $maven.FullName "-Dtest=*Test,*IT" test
```

## Configuration

- Photos default to `../.local/uploads` relative to the backend process. Set `IMAGE_DIR` for another local directory. Keep the storage location persistent and outside the public frontend. The lab always uses its own local directory.
- Optional server-side Cloudinary storage uses `IMAGE_STORAGE=cloudinary`, `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` and `CLOUDINARY_API_SECRET` in the Java process environment. The browser never receives these settings. This adapter uses public image delivery with unguessable names, so use it only for images suitable for public delivery. See [security limitations](SECURITY.md#limitations-before-release).
- The development API reads the root .env file. Environment variables take precedence. Flyway runs on startup, and Hibernate validates mappings. Missing database connectivity stops startup.
- Production uses SPRING_PROFILES_ACTIVE=prod, JDBC_DATABASE_URL, POSTGRES_USER and POSTGRES_PASSWORD supplied by the hosting environment. Use a PostgreSQL JDBC URL with `sslmode=verify-full` and a trusted CA. See the [configuration constraints](DEPLOYMENT.md). SERVER_PORT defaults to 8080. PROD_ORIGINS must include a trusted HTTPS origin for mail links. Set the external MFA key and SMTP parameters per the [production template](ops/.env.example). Private APIs require authenticated sessions. Use HTTPS and read SECURITY.md before considering deployment. Demo mode must be off. By default serve the UI and reverse proxy /api through the same public origin.
- The Vite production build uses /api/v1 on its own origin. For a separate host set VITE_API_BASE_URL before building, as illustrated in frontend/.env.example. Every VITE_ value is public. Keep secrets in backend configuration.
- [Architecture](ARCHITECTURE.md) · [Database and ER diagram](DATABASE_DESIGN.md) · [API contract](API_SPECIFICATION.md) · [Design system](DESIGN_SYSTEM.md) · [Frontend integration](FRONTEND_INTEGRATION.md) · [Roadmap](ROADMAP.md)
