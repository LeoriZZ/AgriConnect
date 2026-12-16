# AgriConnect 2.0

A marketplace for local food in Karnataka. Phase 1 delivers a responsive produce guide backed by PostgreSQL and a database readiness check. The customer, farmer and admin workflows are planned in the [roadmap](ROADMAP.md).

The v2 branch contains the new application. The original mini project is in [legacy](legacy/README.md) on this branch and at the root of main. The two applications both default to port 8080. Run one at a time.

## Windows quick start on the prepared workstation

The prepared workspace has its own JDK 21, PostgreSQL 17.12 cluster and generated development password. The backend launcher detects them and a cached Maven distribution. Open two PowerShell windows. If the servers are running already, go directly to [the local shell](http://127.0.0.1:5173/).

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

The local setup uses 127.0.0.1 on ports 5173 for Vite, 8080 for Spring and 55432 for the portable database. The server uses the dev profile by default. Stop the frontend and API with Ctrl+C in their respective terminals. The portable database stores files under the ignored .local directory. Stop it separately from the project root.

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

## Verify

```powershell
Set-Location D:\javam
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
Invoke-RestMethod http://127.0.0.1:8080/api/v1/categories
npm.cmd run build --prefix frontend
Set-Location backend
mvn.cmd "-Dtest=FoundationIT" test
```

Expect UP, a list of four categories on a fresh database, and a frontend build in frontend/dist. FoundationIT uses the real development database, default dev origins and a random HTTP port. Run it against a dedicated development database only. The regular Maven package goal builds the executable jar. If Maven is only cached here, use the following from the project root for integration testing.

```powershell
$env:JAVA_HOME = (Resolve-Path .local\jdk21.0.13_1).Path
$maven = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-3.9.16" -Recurse -Filter mvn.cmd | Select-Object -First 1
Set-Location backend
& $maven.FullName "-Dtest=FoundationIT" test
```

## Configuration

- The development API reads the root .env file. Environment variables take precedence. Flyway runs on startup, and Hibernate validates mappings. Missing database connectivity stops startup.
- Production uses SPRING_PROFILES_ACTIVE=prod, JDBC_DATABASE_URL, POSTGRES_USER and POSTGRES_PASSWORD supplied by the hosting environment. Use a PostgreSQL JDBC URL with certificate verification and trusted CA configuration. SERVER_PORT defaults to 8080. PROD_ORIGINS is an optional comma-separated list for cross-origin clients. By default serve the UI and reverse proxy /api through the same public origin.
- The Vite production build uses /api/v1 on its own origin. For a separate host set VITE_API_BASE_URL before building, as illustrated in frontend/.env.example. Every VITE_ value is public. Keep secrets in backend configuration.
- [Architecture](ARCHITECTURE.md) · [Database and ER diagram](DATABASE_DESIGN.md) · [API contract](API_SPECIFICATION.md) · [Design system](DESIGN_SYSTEM.md) · [Roadmap](ROADMAP.md)
