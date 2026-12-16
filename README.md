# AgriConnect 2.0

AgriConnect connects Karnataka farms with households. Phase 3 adds persistent accounts, Spring Security sessions, customer addresses, seller approval, listing moderation and administrator auditing to the Phase 2 marketplace. React has temporary authentication controls. Use Swagger to exercise the business workflows until the Phase 4 frontend is built.

The v2 branch contains the new application. The original mini project is in [legacy](legacy/README.md) on this branch and at the root of main. The two applications both default to port 8080. Run one at a time.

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

The local setup uses 127.0.0.1 on ports 5173 for Vite, 8080 for Spring and 55432 for the portable database. The Windows launcher explicitly selects dev. Run `.\start-api.cmd` for accounts and local Swagger on the public database schema. The optional `.\start-api.cmd demo` loads the isolated read-only demonstration catalog in agri_demo. The JAR defaults to prod when run directly. Stop the frontend and API with Ctrl+C in their respective terminals. The portable database stores files under the ignored .local directory. Stop it separately from the project root.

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

## Local accounts

1. In normal mode open [registration](http://127.0.0.1:5173/#register) and select Customer or Farmer. Use a unique email for each local test account, a full name and a password-manager-generated passphrase of 15–128 characters. Phone is optional. There are no shared passwords.
2. After automatic sign-in, reload to verify restoration. Use My account or My farm to sign out. Use separate browser profiles for simultaneous users. The website and Swagger share a session when both use 127.0.0.1.
3. To create an administrator, stop the API with Ctrl+C if it is running in your terminal. In an interactive PowerShell window run `.\start-api.cmd admin` from the root. Enter a new email and use the hidden password prompts. The command exits after setup. Start the API again. If the server is already running elsewhere and the JAR has been built, use the direct command below to avoid rebuilding a locked JAR.
4. In [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) execute GET /api/v1/auth/csrf and paste token into X-CSRF-TOKEN for writes. Sign in through the website or POST /auth/login. Get a fresh token after changing sessions. Never put the session ID in a form.
5. A farmer completes PUT /me/farm. The administrator reviews GET /admin/farmers and PUT /admin/farmers/{id}/verification. A farmer then publishes a draft, or creates a listing after approval. A customer adds an address, adds a product to their cart and checks out. See the [API reference](API_SPECIFICATION.md) for complete payloads.

Direct setup on the prepared machine with PostgreSQL already running

~~~powershell
Set-Location D:\javam\backend
& ..\.local\jdk21.0.13_1\bin\java.exe -jar target\agriconnect-2.0.0-SNAPSHOT.jar --spring.profiles.active=dev --setup-admin --server.port=0
~~~

The [security guide](SECURITY.md) describes sessions, throttling, verification and limitations. The [OpenAPI document](http://127.0.0.1:8080/v3/api-docs) is generated by Springdoc 3.2.1. For manual development startup from backend with JDK 21 and Maven on PATH, set `$env:SPRING_PROFILES_ACTIVE='dev'` and run `mvn.cmd spring-boot:run`. The optional demo catalog contains 36 products, six fictional farms and two fictional buyers. Its accounts cannot sign in, and the previous X-Demo-Actor mechanism is removed.

## Verify

```powershell
Set-Location D:\javam
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
Invoke-RestMethod http://127.0.0.1:8080/api/v1/categories
npm.cmd run build --prefix frontend
Set-Location backend
mvn.cmd "-Dtest=*Test,*IT" test
```

Expect UP, four categories in public or six in the demo, and a frontend build in frontend/dist. The explicit test command runs all unit and integration tests. A normal Maven package runs unit tests and creates the executable JAR. Integration tests require an available development PostgreSQL database with permission to create schemas. They use generated schemas, real HTTP ports and default dev origins. Each integration class removes its own schema after completion. An interrupted test JVM may leave an isolated it_ schema. RestartIT restarts Spring and its pool against the same PostgreSQL server. The rollback test injects a constraint error into its own test schema. Never use production credentials for tests. If Maven is only cached here, use the following from the project root for integration testing.

```powershell
$env:JAVA_HOME = (Resolve-Path .local\jdk21.0.13_1).Path
$maven = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-3.9.16" -Recurse -Filter mvn.cmd | Select-Object -First 1
Set-Location backend
& $maven.FullName "-Dtest=*Test,*IT" test
```

## Configuration

- The development API reads the root .env file. Environment variables take precedence. Flyway runs on startup, and Hibernate validates mappings. Missing database connectivity stops startup.
- Production uses SPRING_PROFILES_ACTIVE=prod, JDBC_DATABASE_URL, POSTGRES_USER and POSTGRES_PASSWORD supplied by the hosting environment. Use a PostgreSQL JDBC URL with certificate verification and trusted CA configuration. SERVER_PORT defaults to 8080. PROD_ORIGINS is an optional comma-separated list for cross-origin clients. Private APIs require authenticated sessions. Use HTTPS and read SECURITY.md before considering deployment. Demo mode must be off. By default serve the UI and reverse proxy /api through the same public origin.
- The Vite production build uses /api/v1 on its own origin. For a separate host set VITE_API_BASE_URL before building, as illustrated in frontend/.env.example. Every VITE_ value is public. Keep secrets in backend configuration.
- [Architecture](ARCHITECTURE.md) · [Database and ER diagram](DATABASE_DESIGN.md) · [API contract](API_SPECIFICATION.md) · [Design system](DESIGN_SYSTEM.md) · [Roadmap](ROADMAP.md)
